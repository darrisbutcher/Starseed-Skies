package net.starseed.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/**
 * The Nether of a new Starseed world: empty space, the arrival island and drifting rocks. The biomes are the Nether's own, so
 * fortresses and bastions still float in it, its mobs still come and its own features still grow on whatever rock there is.
 */
public class VoidNetherGenerator extends ChunkGenerator {
    public static final MapCodec<VoidNetherGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource))
            .apply(instance, VoidNetherGenerator::new));

    public VoidNetherGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState randomState,
            StructureManager structures, BiomeManager biomes, WorldGenRegion region, Set<Holder<Biome>> nearby) {
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (NetherRocks.Block block : NetherRocks.chunk(region.getSeed(), chunk.getPos().x(), chunk.getPos().z())) {
            BlockState state = state(block.id());
            chunk.setBlockState(pos.set(block.x(), block.y(), block.z()), state);
            floor.update(block.x() & 15, block.y(), block.z() & 15, state);
            surface.update(block.x() & 15, block.y(), block.z() & 15, state);
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** After the features, so that nothing of theirs takes the place of the wart and glowstone on the arrival island. */
    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        super.applyBiomeDecoration(level, chunk, structures);
        for (NetherRocks.Block block : NetherRocks.homeDecorations()) {
            if (block.x() >> 4 != chunk.getPos().x() || block.z() >> 4 != chunk.getPos().z()) continue;
            level.setBlock(new BlockPos(block.x(), block.y(), block.z()), state(block.id()), Block.UPDATE_CLIENTS);
        }
    }

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {} // they come by the usual spawning, on whatever rock there is

    @Override
    public int getGenDepth() {
        return 128;
    }

    @Override
    public int getSeaLevel() {
        return 32;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    /** Nothing here: structures are placed as over open space, which is what they float in. */
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return level.getMinY();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        return new NoiseColumn(level.getMinY(), new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState randomState, BlockPos pos, SamplerContext context) {}
}
