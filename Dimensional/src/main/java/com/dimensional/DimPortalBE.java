package com.dimensional;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DimPortalBE extends BlockEntity {
    public int color = 0xA020F0;
    public ResourceLocation target;
    public BlockPos targetPos; // null = go to the dimension's arrival portal

    public DimPortalBE(BlockPos pos, BlockState state) {
        super(ModRegistry.PORTAL_BE.get(), pos, state);
    }

    public void setup(int color, ResourceLocation target, BlockPos targetPos) {
        this.color = color;
        this.target = target;
        this.targetPos = targetPos;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Color", color);
        if (target != null) tag.putString("Target", target.toString());
        if (targetPos != null) tag.putLong("TargetPos", targetPos.asLong());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        color = tag.getInt("Color");
        target = tag.contains("Target") ? new ResourceLocation(tag.getString("Target")) : null;
        targetPos = tag.contains("TargetPos") ? BlockPos.of(tag.getLong("TargetPos")) : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
