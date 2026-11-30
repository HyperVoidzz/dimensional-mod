package com.dimensional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

public class DimPortalBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_SHAPE = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape Z_SHAPE = Block.box(6, 0, 0, 10, 16, 16);

    public DimPortalBlock() {
        super(BlockBehaviour.Properties.of().noCollission().strength(-1.0F, 3600000.0F)
                .sound(SoundType.GLASS).lightLevel(s -> 11).noLootTable());
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DimPortalBE(pos, state);
    }

    /** Portal collapses if the frame is broken (air above/below or along its axis). */
    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        Direction.Axis a = state.getValue(AXIS);
        boolean inPlane = dir.getAxis() == Direction.Axis.Y || dir.getAxis() == a;
        if (inPlane && neighbor.isAir()) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer sp)) return;
        if (sp.getPortalCooldown() > 0) { sp.setPortalCooldown(10); return; }
        if (!(level.getBlockEntity(pos) instanceof DimPortalBE be) || be.target == null) return;

        MinecraftServer server = level.getServer();
        DimensionalData data = DimensionalData.get(server);
        ServerLevel dest = server.getLevel(ResourceKey.create(Registries.DIMENSION, be.target));
        if (dest == null) {
            DimConfig cfg = data.find(be.target);
            if (cfg != null) dest = DimensionFactory.create(server, cfg);
        }
        if (dest == null) {
            ResourceKey<Level> k = ResourceKey.create(Registries.DIMENSION, be.target);
            sp.displayClientMessage(Component.literal("That dimension no longer exists: " + be.target), true);
            return;
        }

        Vec3 at;
        if (be.targetPos != null) {
            dest.getChunk(be.targetPos);
            at = Vec3.atBottomCenterOf(be.targetPos);
        } else {
            DimConfig cfg = data.find(be.target);
            if (cfg == null) return;
            at = DimensionFactory.prepareArrival(dest, cfg, level.dimension().location(), pos, data);
        }
        sp.teleportTo(dest, at.x, at.y, at.z, sp.getYRot(), sp.getXRot());
        sp.setPortalCooldown(100);
    }
}
