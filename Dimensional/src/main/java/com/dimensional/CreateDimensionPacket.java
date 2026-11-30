package com.dimensional;

import com.mojang.logging.LogUtils;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public record CreateDimensionPacket(BlockPos terminal, String name, int worldType, boolean hostile, boolean passive,
                                    boolean structures, boolean bedsExplode, int color) {

    public static void encode(CreateDimensionPacket p, FriendlyByteBuf b) {
        b.writeBlockPos(p.terminal);
        b.writeUtf(p.name, 32);
        b.writeVarInt(p.worldType);
        b.writeBoolean(p.hostile);
        b.writeBoolean(p.passive);
        b.writeBoolean(p.structures);
        b.writeBoolean(p.bedsExplode);
        b.writeInt(p.color);
    }

    public static CreateDimensionPacket decode(FriendlyByteBuf b) {
        return new CreateDimensionPacket(b.readBlockPos(), b.readUtf(32), b.readVarInt(),
                b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readInt());
    }

    public static void handle(CreateDimensionPacket p, Supplier<NetworkEvent.Context> s) {
        NetworkEvent.Context c = s.get();
        c.enqueueWork(() -> {
            ServerPlayer pl = c.getSender();
            if (pl != null) run(p, pl);
        });
        c.setPacketHandled(true);
    }

    private static void msg(ServerPlayer pl, String m) {
        pl.sendSystemMessage(Component.literal(m));
    }

    private static void run(CreateDimensionPacket p, ServerPlayer pl) {
        ServerLevel level = pl.serverLevel();
        MinecraftServer server = level.getServer();
        if (pl.distanceToSqr(Vec3.atCenterOf(p.terminal)) > 100) return;
        if (!level.getBlockState(p.terminal).is(ModRegistry.TERMINAL.get())) return;

        BlockPos portal = PortalUtil.findPortal(level, p.terminal);
        if (portal == null) { msg(pl, "No lit Nether Portal near The Terminal."); return; }

        boolean free = pl.isCreative();
        if (!free && pl.getInventory().countItem(Items.NETHERITE_INGOT) < 1) {
            msg(pl, "Creating a dimension costs 1 Netherite Ingot.");
            return;
        }

        WorldType[] types = WorldType.values();
        DimensionalData data = DimensionalData.get(server);

        String base = p.name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        if (base.length() > 24) base = base.substring(0, 24);
        if (base.isBlank()) base = "world";

        DimConfig cfg = new DimConfig();
        cfg.name = p.name.isBlank() ? "World" : p.name;
        cfg.type = types[Mth.clamp(p.worldType, 0, types.length - 1)];
        cfg.hostile = p.hostile;
        cfg.passive = p.passive;
        cfg.structures = p.structures;
        cfg.bedsExplode = p.bedsExplode;
        cfg.seed = level.random.nextLong();
        cfg.color = p.color < 0 ? Mth.hsvToRgb(level.random.nextFloat(), 0.8F, 1.0F) : (p.color & 0xFFFFFF);

        // terrain material = the block in the main hand (any mod's block works)
        ItemStack held = pl.getMainHandItem();
        if (held.getItem() instanceof BlockItem bi && !(bi.getBlock() instanceof EntityBlock)) {
            BlockState st = bi.getBlock().defaultBlockState();
            if (st.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                cfg.material = ForgeRegistries.BLOCKS.getKey(bi.getBlock());
            }
        }

        cfg.id = new ResourceLocation(Dimensional.MODID, base + "_" + data.nextIndex());
        try {
            DimensionFactory.create(server, cfg);
        } catch (Exception e) {
            LogUtils.getLogger().error("Dimension creation failed", e);
            msg(pl, "Dimension creation failed, see the server log. You were not charged.");
            return;
        }

        if (!free) {
            pl.getInventory().clearOrCountMatchingItems(st -> st.is(Items.NETHERITE_INGOT), 1, pl.inventoryMenu.getCraftSlots());
        }
        data.add(cfg);

        // recolour the portal and point it at the new dimension
        List<BlockPos> blocks = PortalUtil.flood(level, portal);
        for (BlockPos bp : blocks) {
            BlockState old = level.getBlockState(bp);
            if (!old.hasProperty(NetherPortalBlock.AXIS)) continue;
            level.setBlock(bp, ModRegistry.PORTAL.get().defaultBlockState()
                    .setValue(DimPortalBlock.AXIS, old.getValue(NetherPortalBlock.AXIS)), 2);
            if (level.getBlockEntity(bp) instanceof DimPortalBE be) be.setup(cfg.color, cfg.id, null);
        }

        msg(pl, "Dimension '" + cfg.name + "' (" + cfg.type.label + ") created. Step into the portal!");

        award(server, pl, "my_rules", "created");
        if (data.increment(pl.getUUID()) >= 1000) award(server, pl, "omniscient_being", "thousand");
    }

    private static void award(MinecraftServer server, ServerPlayer pl, String id, String criterion) {
        Advancement adv = server.getAdvancements().getAdvancement(new ResourceLocation(Dimensional.MODID, id));
        if (adv != null) pl.getAdvancements().award(adv, criterion);
    }
}
