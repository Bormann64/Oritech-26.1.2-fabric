package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.joml.Vector2d;

import java.util.List;

public final class FabricUraniumPatchFeature extends Feature<FabricUraniumPatchFeatureConfig> {
    public FabricUraniumPatchFeature() {
        super(FabricUraniumPatchFeatureConfig.CODEC);
    }

    private static boolean isAirOrWater(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER);
    }

    @Override
    public boolean place(FeaturePlaceContext<FabricUraniumPatchFeatureConfig> context) {
        var level = context.level();
        if (level.isClientSide()) return false;

        BlockPos pos = context.origin().below(3);
        if (isAirOrWater(level.getBlockState(pos))) placeStructure(pos, context);
        return false;
    }

    private void placeStructure(BlockPos pos, FeaturePlaceContext<FabricUraniumPatchFeatureConfig> context) {
        var random = context.random();
        var config = context.config();
        BlockState oreState = BuiltInRegistries.BLOCK.getValue(config.blockId()).defaultBlockState();
        Block crystal = BuiltInRegistries.BLOCK.getValue(config.crystalId());
        var level = context.level();

        int range = config.number();
        BlockPos closestWall = pos;
        for (BlockPos candidate : BlockPos.withinManhattan(pos, range, range, range)) {
            if (isAirOrWater(level.getBlockState(candidate))) continue;
            closestWall = candidate;
            break;
        }
        if (closestWall.equals(pos)) return;

        Vec3i forward = biggestDirection(closestWall.subtract(pos));
        Direction facing = Direction.getNearest(forward.getX(), forward.getY(), forward.getZ(), Direction.UP);
        Vec3i right = rotate(new Vec3i(0, 0, -1), facing);
        Vec3i up = rotate(new Vec3i(0, 1, 0), facing);

        for (int vein = 0; vein < 3; vein++) {
            Vector2d randomDir = new Vector2d(random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1).normalize();
            int veinLength = random.nextIntBetweenInclusive(5, 9);

            for (int j = 0; j < veinLength; j++) {
                BlockPos test = pos.offset(right.multiply((int) (randomDir.x * j)))
                        .offset(up.multiply((int) (randomDir.y * j)));
                BlockPos test2 = pos.offset(right.multiply((int) (randomDir.x * j + 0.5)))
                        .offset(up.multiply((int) (randomDir.y * j + 0.5)));

                for (int k = 0; k < 5; k++) {
                    BlockPos projected = test.offset(forward.multiply(k));
                    BlockPos projected2 = test2.offset(forward.multiply(k));
                    BlockState first = level.getBlockState(projected);
                    BlockState second = level.getBlockState(projected2);

                    if (isValidReplacement(first)) {
                        createCrystals(projected, level, random, crystal);
                        level.setBlock(projected, oreState, Block.UPDATE_CLIENTS, 0);
                        break;
                    }
                    if (isValidReplacement(second)) {
                        level.setBlock(projected2, oreState, Block.UPDATE_CLIENTS, 0);
                        break;
                    }
                }
                randomDir.add(random.nextFloat() * 0.2, random.nextFloat() * 0.2).normalize();
            }
        }
    }

    private static boolean isValidReplacement(BlockState state) {
        return state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || state.is(BlockTags.STONE_ORE_REPLACEABLES);
    }

    private static void createCrystals(BlockPos pos, WorldGenLevel level, RandomSource random, Block crystal) {
        for (BlockPos neighbor : neighbors(pos)) {
            BlockState neighborState = level.getBlockState(neighbor);
            boolean valid = neighborState.isAir() || neighborState.is(Blocks.WATER);
            if (!valid || random.nextFloat() < 0.7f) continue;

            boolean waterlogged = neighborState.is(Blocks.WATER);
            Direction facing = fromVector(neighbor.subtract(pos));
            if (facing == null) continue;

            BlockState crystalState = crystal.defaultBlockState()
                    .setValue(AmethystClusterBlock.WATERLOGGED, waterlogged)
                    .setValue(AmethystClusterBlock.FACING, facing);
            level.setBlock(neighbor, crystalState, Block.UPDATE_CLIENTS, 0);
        }
    }

    private static List<BlockPos> neighbors(BlockPos pos) {
        return List.of(pos.below(), pos.above(), pos.north(), pos.east(), pos.south(), pos.west());
    }

    private static Vec3i biggestDirection(Vec3i source) {
        int x = Math.abs(source.getX()), y = Math.abs(source.getY()), z = Math.abs(source.getZ());
        if (x > y && x > z) return new Vec3i(Integer.signum(source.getX()), 0, 0);
        if (y > x && y > z) return new Vec3i(0, Integer.signum(source.getY()), 0);
        return new Vec3i(0, 0, Integer.signum(source.getZ()));
    }

    private static Vec3i rotate(Vec3i relative, Direction facing) {
        return switch (facing) {
            case NORTH -> new Vec3i(relative.getZ(), relative.getY(), relative.getX());
            case WEST -> new Vec3i(relative.getX(), relative.getY(), -relative.getZ());
            case SOUTH -> new Vec3i(-relative.getZ(), relative.getY(), -relative.getX());
            case EAST -> new Vec3i(-relative.getX(), relative.getY(), relative.getZ());
            case UP -> new Vec3i(-relative.getZ(), -relative.getX(), -relative.getY());
            case DOWN -> new Vec3i(relative.getZ(), relative.getX(), relative.getY());
        };
    }

    private static Direction fromVector(Vec3i vector) {
        int x = vector.getX(), y = vector.getY(), z = vector.getZ();
        if (x == 0 && y == 0 && z > 0) return Direction.SOUTH;
        if (x == 0 && y == 0 && z < 0) return Direction.NORTH;
        if (x == 0 && z == 0 && y > 0) return Direction.UP;
        if (x == 0 && z == 0 && y < 0) return Direction.DOWN;
        if (y == 0 && z == 0 && x > 0) return Direction.EAST;
        if (y == 0 && z == 0 && x < 0) return Direction.WEST;
        return null;
    }
}
