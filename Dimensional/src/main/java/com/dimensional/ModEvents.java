package com.dimensional;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ModEvents {

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent e) {
        DimensionFactory.clearCache();
        DimensionalData data = DimensionalData.get(e.getServer());
        for (DimConfig c : data.dims) {
            try {
                DimensionFactory.create(e.getServer(), c);
            } catch (Exception ex) {
                LogUtils.getLogger().error("Could not restore dimension {}", c.id, ex);
            }
        }
    }

    private static DimConfig configFor(Level level) {
        if (level.isClientSide || level.getServer() == null) return null;
        if (!Dimensional.MODID.equals(level.dimension().location().getNamespace())) return null;
        return DimensionalData.get(level.getServer()).find(level.dimension().location());
    }

    @SubscribeEvent
    public void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn e) {
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION && t != MobSpawnType.PATROL
                && t != MobSpawnType.STRUCTURE && t != MobSpawnType.REINFORCEMENT) return;
        DimConfig c = configFor(e.getLevel().getLevel());
        if (c == null) return;
        Mob mob = e.getEntity();
        boolean monster = mob.getType().getCategory() == MobCategory.MONSTER;
        if ((monster && !c.hostile) || (!monster && !c.passive)) e.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public void onSleep(PlayerSleepInBedEvent e) {
        Player p = e.getEntity();
        Level level = p.level();
        DimConfig c = configFor(level);
        if (c == null) return;
        BlockPos pos = e.getPos();
        if (c.bedsExplode) {
            level.removeBlock(pos, false);
            Vec3 v = Vec3.atCenterOf(pos);
            level.explode(null, level.damageSources().badRespawnPointExplosion(v), null,
                    v.x, v.y, v.z, 5.0F, true, Level.ExplosionInteraction.BLOCK);
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        } else if (!level.dimensionType().bedWorks() && p instanceof ServerPlayer sp) {
            sp.setRespawnPosition(level.dimension(), pos, sp.getYRot(), false, true);
            sp.displayClientMessage(Component.literal("Respawn point set."), true);
            e.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        }
    }
}
