package com.dimensional;

import com.google.common.collect.ImmutableList;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.Map;

public class DimensionFactory {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static LevelStorageSource.LevelStorageAccess storageCache;

    private static final ChunkProgressListener NOOP = new ChunkProgressListener() {
        public void updateSpawnPos(ChunkPos p) {}
        public void onStatusChange(ChunkPos p, @Nullable ChunkStatus s) {}
        public void start() {}
        public void stop() {}
    };

    /** Creates (or returns) the live ServerLevel for this config. Safe to call at runtime. */
    public static ServerLevel create(MinecraftServer server, DimConfig cfg) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, cfg.id);
        Map<ResourceKey<Level>, ServerLevel> levels = server.forgeGetWorldMap();
        ServerLevel existing = levels.get(key);
        if (existing != null) return existing;

        RegistryAccess access = server.registryAccess();
        Holder<DimensionType> dimType = access.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(cfg.type.dimensionType);
        LevelStem stem = new LevelStem(dimType, makeGenerator(access, cfg));

        ServerLevel overworld = server.overworld();
        DerivedLevelData data = new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData());
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(), storage(server), data, key, stem,
                NOOP, false, cfg.seed, ImmutableList.of(), false, overworld.getRandomSequences());

        overworld.getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder()));
        levels.put(key, level);
        MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
        LOGGER.info("Created dimension {} ({})", cfg.id, cfg.type);
        return level;
    }

    private static LevelStorageSource.LevelStorageAccess storage(MinecraftServer server) {
        if (storageCache != null) return storageCache;
        try {
            for (Field f : MinecraftServer.class.getDeclaredFields()) {
                if (f.getType() == LevelStorageSource.LevelStorageAccess.class) {
                    f.setAccessible(true);
                    return storageCache = (LevelStorageSource.LevelStorageAccess) f.get(server);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("Could not find level storage access");
    }

    public static void clearCache() { storageCache = null; }

    // ------------------------------------------------------------------ generators

    private static ChunkGenerator makeGenerator(RegistryAccess access, DimConfig cfg) {
        HolderGetter<Biome> biomes = access.lookupOrThrow(Registries.BIOME);
        Block mat = null;
        if (cfg.material != null) {
            Block b = ForgeRegistries.BLOCKS.getValue(cfg.material);
            if (b != null && b != Blocks.AIR) mat = b;
        }
        WorldType t = cfg.type;
        if (t == WorldType.SUPERFLAT || t == WorldType.NOODLE || t == WorldType.VOID) {
            return flat(access, biomes, t, mat == null ? Blocks.STONE : mat);
        }

        HolderGetter<NoiseGeneratorSettings> ns = access.lookupOrThrow(Registries.NOISE_SETTINGS);
        HolderGetter<MultiNoiseBiomeSourceParameterList> mn = access.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);

        BiomeSource source;
        ResourceKey<NoiseGeneratorSettings> key;
        switch (t) {
            case NETHER -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER));
                key = NoiseGeneratorSettings.NETHER;
            }
            case END -> {
                source = TheEndBiomeSource.create(biomes);
                key = NoiseGeneratorSettings.END;
            }
            case CAVES -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
                key = NoiseGeneratorSettings.CAVES;
            }
            case AMPLIFIED -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
                key = NoiseGeneratorSettings.AMPLIFIED;
            }
            case LARGE_BIOMES -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
                key = NoiseGeneratorSettings.LARGE_BIOMES;
            }
            case FLOATING_ISLANDS -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
                key = NoiseGeneratorSettings.FLOATING_ISLANDS;
            }
            default -> {
                source = MultiNoiseBiomeSource.createFromPreset(mn.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
                key = NoiseGeneratorSettings.OVERWORLD;
            }
        }
        Holder<NoiseGeneratorSettings> settings = ns.getOrThrow(key);
        if (mat != null) {
            NoiseGeneratorSettings b = settings.value();
            settings = Holder.direct(new NoiseGeneratorSettings(b.noiseSettings(), mat.defaultBlockState(),
                    b.defaultFluid(), b.noiseRouter(), b.surfaceRule(), b.spawnTarget(), b.seaLevel(),
                    b.disableMobGeneration(), b.aquifersEnabled(), b.oreVeinsEnabled(), b.useLegacyRandomSource()));
        }
        return new DimGenerator(source, settings, cfg.structures);
    }

    private static ChunkGenerator flat(RegistryAccess access, HolderGetter<Biome> biomes, WorldType t, Block mat) {
        FlatLevelGeneratorSettings s = FlatLevelGeneratorSettings.getDefault(biomes,
                access.lookupOrThrow(Registries.STRUCTURE_SET), access.lookupOrThrow(Registries.PLACED_FEATURE));
        s.getLayersInfo().clear();
        s.setBiome(biomes.getOrThrow(t == WorldType.VOID ? Biomes.THE_VOID : Biomes.PLAINS));
        if (t == WorldType.SUPERFLAT) {
            s.getLayersInfo().add(new FlatLayerInfo(1, Blocks.BEDROCK));
            s.getLayersInfo().add(new FlatLayerInfo(3, mat));
        } else if (t == WorldType.NOODLE) {
            // thin one-block "noodles" of material separated by 3 air blocks
            s.getLayersInfo().add(new FlatLayerInfo(1, Blocks.BEDROCK));
            for (int i = 0; i < 24; i++) {
                s.getLayersInfo().add(new FlatLayerInfo(3, Blocks.AIR));
                s.getLayersInfo().add(new FlatLayerInfo(1, mat));
            }
        }
        s.updateLayers();
        return new FlatLevelSource(s);
    }

    // ------------------------------------------------------------------ arrival portal

    /**
     * Builds (once) a small platform and a return portal in the new dimension and returns the spot to stand.
     * The return portal is retargeted at wherever the player came from.
     */
    public static Vec3 prepareArrival(ServerLevel level, DimConfig cfg, ResourceLocation originDim, BlockPos originPos,
                                      DimensionalData data) {
        final int px = -2, pz = 0;
        level.getChunk(px >> 4, pz >> 4);
        boolean built = cfg.arrivalY != Integer.MIN_VALUE;
        int y0 = cfg.arrivalY;
        if (!built) {
            if (level.dimensionType().hasCeiling()) {
                y0 = 64;
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
                for (int y = 100; y > level.getMinBuildHeight() + 4; y--) {
                    m.set(px, y, pz);
                    if (!level.getBlockState(m).isAir() && level.getBlockState(m.above()).isAir()
                            && level.getBlockState(m.above(2)).isAir()) { y0 = y + 1; break; }
                }
            } else {
                int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz);
                y0 = h <= level.getMinBuildHeight() + 1 ? 80 : h;
            }
            y0 = Math.min(y0, level.getMaxBuildHeight() - 10);
            y0 = Math.max(y0, level.getMinBuildHeight() + 5);
            cfg.arrivalY = y0;
            data.setDirty();
        }

        BlockPos interior = new BlockPos(px + 1, y0 + 1, pz);
        if (!level.getBlockState(interior).is(ModRegistry.PORTAL.get())) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = px - 1; x <= px + 4; x++)
                for (int z = pz - 1; z <= pz + 3; z++) {
                    m.set(x, y0 - 1, z);
                    level.setBlock(m, Blocks.OBSIDIAN.defaultBlockState(), 2);
                    for (int y = y0; y <= y0 + 5; y++) {
                        m.set(x, y, z);
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            for (int x = px; x <= px + 3; x++)
                for (int y = y0; y <= y0 + 4; y++) {
                    boolean edge = x == px || x == px + 3 || y == y0 || y == y0 + 4;
                    m.set(x, y, pz);
                    level.setBlock(m, edge ? Blocks.OBSIDIAN.defaultBlockState()
                            : ModRegistry.PORTAL.get().defaultBlockState(), 2);
                }
        }
        // retarget every portal block of the return portal at the origin
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = px + 1; x <= px + 2; x++)
            for (int y = y0 + 1; y <= y0 + 3; y++) {
                m.set(x, y, pz);
                if (level.getBlockEntity(m) instanceof DimPortalBE be) be.setup(cfg.color, originDim, originPos);
            }
        return new Vec3(px + 2.0, y0, pz + 2.0);
    }
}
