package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

public final class FabricResourceNodeFeature extends Feature<FabricResourceNodeFeatureConfig> {
    public FabricResourceNodeFeature() {
        super(FabricResourceNodeFeatureConfig.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<FabricResourceNodeFeatureConfig> context) {
        var level = context.level();
        if (level.isClientSide()) return false;

        BlockPos origin = context.origin();
        BlockPos testPos = origin;
        BlockPos deepNodePos = origin;
        BlockPos boulderPos = origin;
        boolean solidBlockFound = false;

        for (int y = origin.getY(); y > level.getMinY(); y--) {
            BlockPos downPos = testPos.below();
            var state = level.getBlockState(downPos);
            if (state.is(Blocks.BEDROCK)) {
                deepNodePos = testPos;
                break;
            } else if (state.isRedstoneConductor(level, downPos) && !solidBlockFound) {
                boulderPos = downPos;
                testPos = downPos;
                solidBlockFound = true;
            } else {
                testPos = downPos;
            }
        }

        // Match the upstream Oritech placement guard: resource nodes need a
        // substantial solid layer between the surface boulder and bedrock.
        if (!solidBlockFound || boulderPos.getY() < deepNodePos.getY() + 10) return false;

        // Oritech's easyFindFeatures default is true: expose a small boulder
        // above the hidden bedrock deposit to make deposits discoverable.
        placeSurfaceBoulder(boulderPos, context);
        placeBedrockNode(deepNodePos, context);
        return true;
    }

    private void placeBedrockNode(BlockPos startPos, FeaturePlaceContext<FabricResourceNodeFeatureConfig> context) {
        var level = context.level();
        var random = context.random();
        var config = context.config();
        var orePool = new FabricWeightedBlockPool(config.nodeOres());
        var radius = config.nodeSize();
        var overlay = BuiltInRegistries.BLOCK.getValue(config.overlayBlock()).defaultBlockState();
        var noise = new ImprovedNoise(random);

        BlockPos center = startPos.above(radius - 2);
        for (BlockPos pos : BlockPos.withinManhattan(center, radius, radius, radius)) {
            double noisyDistance = Math.sqrt(pos.distSqr(center)) + noise.noise(pos.getX(), pos.getY(), pos.getZ());
            if (noisyDistance > radius
                    || pos.getY() >= startPos.getY() + config.overlayHeight() + 3
                    + noise.noise(pos.getX(), pos.getY() + 2, pos.getZ())) {
                continue;
            }

            if (pos.getY() <= startPos.getY() + 1 && random.nextDouble() <= config.nodeOreChance()) {
                level.setBlock(pos, orePool.getRandom(random), 0x10);
            } else if (pos.getY() > startPos.getY() + 1
                    && pos.getY() <= startPos.getY() + config.overlayHeight() + 1) {
                level.setBlock(pos, overlay, 0x10);
            } else if (pos.getY() > startPos.getY() + 1) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 0x10);
            }
        }
    }

    private void placeSurfaceBoulder(BlockPos startPos, FeaturePlaceContext<FabricResourceNodeFeatureConfig> context) {
        var random = context.random();
        int radius = context.config().boulderRadius();
        var movedCenter = startPos.relative(Axis.getRandom(random), random.nextIntBetweenInclusive(0, radius - 1));
        var orePool = new FabricWeightedBlockPool(context.config().boulderOres());
        var noise = new ImprovedNoise(random);

        for (BlockPos pos : BlockPos.withinManhattan(movedCenter, radius, radius, radius)) {
            if (Math.sqrt(pos.distSqr(movedCenter)) > radius + noise.noise(pos.getX(), pos.getY(), pos.getZ())) {
                continue;
            }
            context.level().setBlock(pos, orePool.getRandom(random), 0x10);
        }
    }
}
