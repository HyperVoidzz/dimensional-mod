package com.dimensional;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class DimensionalData extends SavedData {
    public final List<DimConfig> dims = new ArrayList<>();
    public final Map<UUID, Integer> counts = new HashMap<>();
    private int next = 1;

    public static DimensionalData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DimensionalData::load, DimensionalData::new, "dimensional");
    }

    public DimConfig find(ResourceLocation id) {
        for (DimConfig c : dims) if (c.id.equals(id)) return c;
        return null;
    }

    public int nextIndex() {
        setDirty();
        return next++;
    }

    public void add(DimConfig c) {
        dims.add(c);
        setDirty();
    }

    public int increment(UUID player) {
        int n = counts.merge(player, 1, Integer::sum);
        setDirty();
        return n;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag l = new ListTag();
        for (DimConfig c : dims) l.add(c.save());
        tag.put("Dims", l);
        CompoundTag cs = new CompoundTag();
        counts.forEach((k, v) -> cs.putInt(k.toString(), v));
        tag.put("Counts", cs);
        tag.putInt("Next", next);
        return tag;
    }

    public static DimensionalData load(CompoundTag tag) {
        DimensionalData d = new DimensionalData();
        ListTag l = tag.getList("Dims", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) d.dims.add(DimConfig.load(l.getCompound(i)));
        CompoundTag cs = tag.getCompound("Counts");
        for (String k : cs.getAllKeys()) d.counts.put(UUID.fromString(k), cs.getInt(k));
        d.next = Math.max(1, tag.getInt("Next"));
        return d;
    }
}
