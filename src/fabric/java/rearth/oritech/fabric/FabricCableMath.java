package rearth.oritech.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Shared cable curve and endpoint pairing math used by cable search and rendering. */
public final class FabricCableMath {
    private FabricCableMath() {
    }

    public static Vec3 getAt(Vec3 start, Vec3 end, float t) {
        Vec3 totalOffset = end.subtract(start);
        double totalLength = totalOffset.length();
        double sag = Math.min(totalLength * 0.05, 4.0);

        Vec3 currentPos = start.add(totalOffset.scale(t));
        double sagY = -sag * 4.0 * t * (1.0 - t);
        return currentPos.add(0.0, sagY, 0.0);
    }

    public static CablePair createCablePair(
            BlockPos startPole, Direction startFacing,
            BlockPos targetPole, Direction targetFacing) {
        Vec3 startCenter = Vec3.atCenterOf(startPole);
        Vec3 targetCenter = Vec3.atCenterOf(targetPole);
        Vec3 startSide = Vec3.atLowerCornerOf(startFacing.getUnitVec3i());
        Vec3 targetSide = Vec3.atLowerCornerOf(targetFacing.getUnitVec3i());

        Vec3 startA = startCenter.add(startSide);
        Vec3 startB = startCenter.subtract(startSide);
        Vec3 targetA = targetCenter.add(targetSide);
        Vec3 targetB = targetCenter.subtract(targetSide);

        double directDistance = startA.distanceToSqr(targetA) + startB.distanceToSqr(targetB);
        double crossedDistance = startA.distanceToSqr(targetB) + startB.distanceToSqr(targetA);

        if (directDistance < crossedDistance) {
            return new CablePair(startA, targetA, startB, targetB);
        }
        return new CablePair(startA, targetB, startB, targetA);
    }

    public record CablePair(Vec3 firstStart, Vec3 firstEnd, Vec3 secondStart, Vec3 secondEnd) {
    }
}
