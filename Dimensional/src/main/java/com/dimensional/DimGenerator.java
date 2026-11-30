package com.dimensional;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Noise generator that can optionally switch off structure generation. */
public class DimGenerator extends NoiseBasedChunkGenerator {
    private final boolean structures;

    public DimGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, boolean structures) {
        super(biomes, settings);
        this.structures = structures;
    }

    @Override
    public void createStructures(RegistryAccess access, ChunkGeneratorStructureState state, StructureManager sm,
                                 ChunkAccess chunk, StructureTemplateManager templates) {
        if (structures) super.createStructures(access, state, sm, chunk, templates);
    }
}
