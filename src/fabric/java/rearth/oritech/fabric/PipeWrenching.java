package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Shared ray-selection helper matching the original GenericPipeBlock wrench geometry. */
public final class PipeWrenching {
    private PipeWrenching() {
    }

    public static Direction getInteractDirection(BlockState state, BlockPos pos, Player player,
                                                 int armWidth, Predicate<Direction> connected) {
        int min = (16 - armWidth) / 2;
        int max = min + armWidth;
        List<VoxelShape> shapes = new ArrayList<>();
        if (connected.test(Direction.NORTH)) shapes.add(Block.box(min, min, 0, max, max, min));
        if (connected.test(Direction.EAST)) shapes.add(Block.box(max, min, min, 16, max, max));
        if (connected.test(Direction.SOUTH)) shapes.add(Block.box(min, min, max, max, max, 16));
        if (connected.test(Direction.WEST)) shapes.add(Block.box(0, min, min, min, max, max));
        if (connected.test(Direction.UP)) shapes.add(Block.box(min, max, min, max, 16, max));
        if (connected.test(Direction.DOWN)) shapes.add(Block.box(min, 0, min, max, min, max));
        shapes.add(Block.box(min, min, min, max, max, max));

        VoxelShape targetShape = shapes.getFirst();
        double nearestDistance = Double.MAX_VALUE;
        Vec3 hitPosition = Vec3.ZERO;
        Vec3 start = player.getEyePosition(0.0F);
        Vec3 end = start.add(player.getViewVector(0.0F).scale(5.0));
        for (VoxelShape shape : shapes) {
            var hit = shape.clip(start, end, pos);
            if (hit == null) continue;
            if (shape == shapes.getLast() && nearestDistance < Double.MAX_VALUE) continue;
            double distance = hit.getLocation().distanceTo(start);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                targetShape = shape;
                hitPosition = hit.getLocation();
            }
        }

        Vec3 center = targetShape.bounds().getCenter();
        Vec3 difference = center.subtract(new Vec3(0.5, 0.5, 0.5));
        if (difference.equals(Vec3.ZERO)) {
            difference = hitPosition.subtract(center.add(Vec3.atLowerCornerOf(pos)));
        }
        return Direction.getApproximateNearest(difference.x, difference.y, difference.z);
    }
}
