package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

public final class FabricOilSpringFeature extends Feature<FabricOilSpringFeatureConfig> {
    private static final int MIN_SURFACE_PATCHES = 3;
    private static final int MAX_SURFACE_PATCHES = 5;
    private static final int MIN_PATCH_DISTANCE = 2;
    private static final int MAX_PATCH_DISTANCE = 4;

    public FabricOilSpringFeature() {
        super(FabricOilSpringFeatureConfig.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<FabricOilSpringFeatureConfig> context) {
        var level = context.level();
        BlockPos testPos = context.origin();

        if (level.isClientSide()) return false;

        for (int y = 0; y < level.getHeight(); y++) {
            testPos = testPos.above();
            var state = level.getBlockState(testPos);
            if ((state.is(BlockTags.DIRT) || state.is(BlockTags.SAND))
                    && level.getBlockState(testPos.above()).isAir()) {
                placeStructure(testPos, context);
                return true;
            }
        }
        return false;
    }

    private void placeStructure(BlockPos surfacePos, FeaturePlaceContext<FabricOilSpringFeatureConfig> context) {
        var random = context.random();
        var config = context.config();
        var state = BuiltInRegistries.BLOCK.getValue(config.blockId()).defaultBlockState();
        var level = context.level();

        int variation = random.nextIntBetweenInclusive((int) (-config.number() * 0.5f), config.number());
        int height = Math.max(config.number() + variation, 13);
        int depth = height * 2;

        BlockPos bottomEnd = surfacePos.below(depth);
        BlockPos center = bottomEnd.offset(
                random.nextIntBetweenInclusive(-2, 2),
                random.nextIntBetweenInclusive(-3, 3),
                random.nextIntBetweenInclusive(0, height / 2));
        var noise = new ImprovedNoise(random);

        for (int x = 0; x < depth + 2; x++) {
            for (int y = 0; y < depth + 2; y++) {
                for (int z = 0; z < depth + 2; z++) {
                    BlockPos point = new BlockPos(x - height, y - height, z - height).offset(bottomEnd);
                    double distance = Math.sqrt(point.distSqr(center));
                    double noiseOffset = noise.noise(x, y, z);
                    if (distance <= height + noiseOffset - 2) {
                        level.setBlock(point, state, 0x10);
                    } else if (distance <= height + noiseOffset) {
                        level.setBlock(point, Blocks.STONE.defaultBlockState(), 0x10);
                    }
                }
            }
        }

        // Port keeps Oritech's default easy-to-find oil fountain behavior.
        for (int i = 0; i < height; i++) {
            level.setBlock(surfacePos.above(i), state, 0x10);
        }
        placeSurfaceBasin(surfacePos, context);
        placeSurfacePatches(surfacePos, state, context);

        for (int i = 1; i < depth + 5; i++) {
            level.setBlock(surfacePos.below(i), state, 0x10);
        }
    }

    private void placeSurfaceBasin(BlockPos surfacePos, FeaturePlaceContext<FabricOilSpringFeatureConfig> context) {
        var level = context.level();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos basinPos = surfacePos.relative(direction);
            var basinState = level.getBlockState(basinPos);
            if ((basinState.is(BlockTags.DIRT) || basinState.is(BlockTags.SAND))
                    && level.getBlockState(basinPos.above()).isAir()) {
                level.setBlock(basinPos, Blocks.AIR.defaultBlockState(), 0x10);
            }
        }
    }

    private void placeSurfacePatches(BlockPos surfacePos, BlockState oilState,
                                     FeaturePlaceContext<FabricOilSpringFeatureConfig> context) {
        var level = context.level();
        var random = context.random();
        int patchCount = random.nextIntBetweenInclusive(MIN_SURFACE_PATCHES, MAX_SURFACE_PATCHES);

        for (int patch = 0; patch < patchCount; patch++) {
            int offsetX;
            int offsetZ;
            do {
                offsetX = random.nextIntBetweenInclusive(-MAX_PATCH_DISTANCE, MAX_PATCH_DISTANCE);
                offsetZ = random.nextIntBetweenInclusive(-MAX_PATCH_DISTANCE, MAX_PATCH_DISTANCE);
            } while (offsetX * offsetX + offsetZ * offsetZ < MIN_PATCH_DISTANCE * MIN_PATCH_DISTANCE);

            BlockPos patchCenter = surfacePos.offset(offsetX, 0, offsetZ);
            int radius = random.nextIntBetweenInclusive(1, 2);
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z > radius * radius || random.nextFloat() < 0.15f) continue;
                    BlockPos column = patchCenter.offset(x, 0, z);
                    int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, column.getX(), column.getZ()) - 1;
                    BlockPos target = new BlockPos(column.getX(), surfaceY, column.getZ());
                    var targetState = level.getBlockState(target);
                    if ((targetState.is(BlockTags.DIRT) || targetState.is(BlockTags.SAND))
                            && level.getBlockState(target.above()).isAir()) {
                        level.setBlock(target, oilState, 0x10);
                    }
                }
            }
        }
    }
}
