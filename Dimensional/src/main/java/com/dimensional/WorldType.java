package com.dimensional;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;

public enum WorldType {
    REGULAR("Regular", BuiltinDimensionTypes.OVERWORLD),
    NETHER("Nether", BuiltinDimensionTypes.NETHER),
    END("The End", BuiltinDimensionTypes.END),
    NOODLE("Noodle", BuiltinDimensionTypes.OVERWORLD),
    CAVES("Caves", BuiltinDimensionTypes.OVERWORLD_CAVES),
    AMPLIFIED("Amplified", BuiltinDimensionTypes.OVERWORLD),
    LARGE_BIOMES("Large Biomes", BuiltinDimensionTypes.OVERWORLD),
    FLOATING_ISLANDS("Floating Islands", BuiltinDimensionTypes.OVERWORLD),
    SUPERFLAT("Superflat", BuiltinDimensionTypes.OVERWORLD),
    VOID("Void", BuiltinDimensionTypes.OVERWORLD);

    public final String label;
    public final ResourceKey<DimensionType> dimensionType;

    WorldType(String label, ResourceKey<DimensionType> t) {
        this.label = label;
        this.dimensionType = t;
    }
}
