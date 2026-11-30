package com.dimensional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class TerminalBlock extends Block {
    public TerminalBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                .strength(5.0F, 600.0F).sound(SoundType.METAL).lightLevel(s -> 7));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (PortalUtil.findPortal(level, pos) == null) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal(
                        "The Terminal must be within 8 blocks of a lit Nether Portal."), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dimensional.client.ClientHooks.open(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
