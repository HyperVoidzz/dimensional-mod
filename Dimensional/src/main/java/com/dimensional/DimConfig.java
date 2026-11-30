package com.dimensional;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public class DimConfig {
    public ResourceLocation id;
    public String name = "";
    public WorldType type = WorldType.REGULAR;
    public boolean hostile = true, passive = true, structures = true, bedsExplode = false;
    public ResourceLocation material; // nullable = dimension default block
    public long seed;
    public int color;
    public int arrivalY = Integer.MIN_VALUE;

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Id", id.toString());
        t.putString("Name", name);
        t.putString("Type", type.name());
        t.putBoolean("Hostile", hostile);
        t.putBoolean("Passive", passive);
        t.putBoolean("Structures", structures);
        t.putBoolean("BedsExplode", bedsExplode);
        if (material != null) t.putString("Material", material.toString());
        t.putLong("Seed", seed);
        t.putInt("Color", color);
        t.putInt("ArrivalY", arrivalY);
        return t;
    }

    public static DimConfig load(CompoundTag t) {
        DimConfig c = new DimConfig();
        c.id = new ResourceLocation(t.getString("Id"));
        c.name = t.getString("Name");
        try { c.type = WorldType.valueOf(t.getString("Type")); } catch (Exception ignored) {}
        c.hostile = t.getBoolean("Hostile");
        c.passive = t.getBoolean("Passive");
        c.structures = t.getBoolean("Structures");
        c.bedsExplode = t.getBoolean("BedsExplode");
        if (t.contains("Material")) c.material = new ResourceLocation(t.getString("Material"));
        c.seed = t.getLong("Seed");
        c.color = t.getInt("Color");
        c.arrivalY = t.contains("ArrivalY") ? t.getInt("ArrivalY") : Integer.MIN_VALUE;
        return c;
    }
}
