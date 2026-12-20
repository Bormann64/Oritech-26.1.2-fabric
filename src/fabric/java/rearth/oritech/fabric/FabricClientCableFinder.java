package rearth.oritech.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** Client-side ray/curve search for the two cables between nearby Energy Transmission Poles. */
public final class FabricClientCableFinder {
    private static final int POLE_SEARCH_RADIUS = 196;
    private static final double CABLE_HIT_RADIUS = 1.5;

    private FabricClientCableFinder() {
    }

    public record CableHit(
            BlockPos poleA,
            BlockPos poleB,
            Vec3 selectedStart,
            Vec3 selectedEnd,
            Vec3 parallelStart,
            Vec3 parallelEnd) {
    }

    public static CableHit findLookedAtCable(Player player, float reachDistance) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return null;

        Vec3 eyePos = player.getEyePosition(1.0F);
        Vec3 lookDir = player.getViewVector(1.0F).normalize();

        BlockPos minPos = BlockPos.containing(eyePos.add(
                -POLE_SEARCH_RADIUS, -POLE_SEARCH_RADIUS, -POLE_SEARCH_RADIUS));
        BlockPos maxPos = BlockPos.containing(eyePos.add(
                POLE_SEARCH_RADIUS, POLE_SEARCH_RADIUS, POLE_SEARCH_RADIUS));
        var nearbyPoles = new ArrayList<EnergyTransmissionPoleBlockEntity>();

        for (int chunkX = minPos.getX() >> 4; chunkX <= maxPos.getX() >> 4; chunkX++) {
            for (int chunkZ = minPos.getZ() >> 4; chunkZ <= maxPos.getZ() >> 4; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) continue;
                for (var blockEntity : level.getChunk(chunkX, chunkZ).getBlockEntities().values()) {
                    if (blockEntity instanceof EnergyTransmissionPoleBlockEntity pole
                            && player.distanceToSqr(Vec3.atCenterOf(pole.getBlockPos()))
                            < (double) POLE_SEARCH_RADIUS * POLE_SEARCH_RADIUS) {
                        nearbyPoles.add(pole);
                    }
                }
            }
        }

        double bestDistanceSquared = Double.MAX_VALUE;
        CableHit bestHit = null;

        for (EnergyTransmissionPoleBlockEntity startPole : nearbyPoles) {
            BlockPos startPos = startPole.getBlockPos();
            for (EnergyTransmissionPoleBlockEntity.ConnectionTarget target : startPole.getConnections()) {
                BlockPos endPos = target.pos();
                Vec3 startCenter = Vec3.atCenterOf(startPos);
                Vec3 endCenter = Vec3.atCenterOf(endPos);
                if (!isPlayerNearCableBounds(player, startCenter, endCenter, reachDistance)) continue;

                FabricCableMath.CablePair pair = FabricCableMath.createCablePair(
                        startPos, startPole.getFacingForMultiblock(), endPos, target.facing());

                RayResult firstResult = raycastCable(
                        pair.firstStart(), pair.firstEnd(), eyePos, lookDir, reachDistance);
                if (firstResult != null && firstResult.distanceSquared() < bestDistanceSquared) {
                    bestDistanceSquared = firstResult.distanceSquared();
                    bestHit = new CableHit(startPos, endPos,
                            pair.firstStart(), pair.firstEnd(), pair.secondStart(), pair.secondEnd());
                }

                RayResult secondResult = raycastCable(
                        pair.secondStart(), pair.secondEnd(), eyePos, lookDir, reachDistance);
                if (secondResult != null && secondResult.distanceSquared() < bestDistanceSquared) {
                    bestDistanceSquared = secondResult.distanceSquared();
                    bestHit = new CableHit(startPos, endPos,
                            pair.secondStart(), pair.secondEnd(), pair.firstStart(), pair.firstEnd());
                }
            }
        }

        return bestHit;
    }

    private static boolean isPlayerNearCableBounds(Player player, Vec3 start, Vec3 end, float reach) {
        double minX = Math.min(start.x, end.x) - reach;
        double minY = Math.min(start.y, end.y) - reach - 10.0;
        double minZ = Math.min(start.z, end.z) - reach;
        double maxX = Math.max(start.x, end.x) + reach;
        double maxY = Math.max(start.y, end.y) + reach;
        double maxZ = Math.max(start.z, end.z) + reach;
        Vec3 playerPosition = player.position();

        return playerPosition.x >= minX && playerPosition.x <= maxX
                && playerPosition.y >= minY && playerPosition.y <= maxY
                && playerPosition.z >= minZ && playerPosition.z <= maxZ;
    }

    private static RayResult raycastCable(
            Vec3 start, Vec3 end, Vec3 eyePos, Vec3 lookDir, float reachDistance) {
        int segments = Mth.clamp((int) start.distanceTo(end), 8, 128);
        double hitRadiusSquared = CABLE_HIT_RADIUS * CABLE_HIT_RADIUS;
        double reachSquared = (double) reachDistance * reachDistance;

        Vec3 previousPoint = FabricCableMath.getAt(start, end, 0.0F);
        RayResult bestLocal = null;
        double bestLocalDistance = Double.MAX_VALUE;

        for (int segment = 1; segment <= segments; segment++) {
            float t = (float) segment / segments;
            Vec3 nextPoint = FabricCableMath.getAt(start, end, t);
            Vec3 closestOnSegment = getClosestPointOnSegment(previousPoint, nextPoint, eyePos, lookDir);

            if (distanceSquaredPointToRay(closestOnSegment, eyePos, lookDir) < hitRadiusSquared) {
                double distanceSquared = eyePos.distanceToSqr(closestOnSegment);
                if (distanceSquared < reachSquared && distanceSquared < bestLocalDistance) {
                    bestLocalDistance = distanceSquared;
                    bestLocal = new RayResult(distanceSquared);
                }
            }
            previousPoint = nextPoint;
        }
        return bestLocal;
    }

    private static Vec3 getClosestPointOnSegment(
            Vec3 segmentStart, Vec3 segmentEnd, Vec3 rayOrigin, Vec3 rayDirection) {
        Vec3 u = rayDirection;
        Vec3 v = segmentEnd.subtract(segmentStart);
        Vec3 w = rayOrigin.subtract(segmentStart);
        double a = u.dot(u);
        double b = u.dot(v);
        double c = v.dot(v);
        double d = u.dot(w);
        double e = v.dot(w);
        double determinant = a * c - b * b;

        double segmentParameter;
        if (determinant < 1.0E-8) {
            segmentParameter = b > c ? d / b : e / c;
        } else {
            segmentParameter = (a * e - b * d) / determinant;
        }
        return segmentStart.add(v.scale(Mth.clamp(segmentParameter, 0.0, 1.0)));
    }

    private static double distanceSquaredPointToRay(Vec3 point, Vec3 rayOrigin, Vec3 rayDirection) {
        Vec3 offset = point.subtract(rayOrigin);
        double projection = Math.max(0.0, offset.dot(rayDirection));
        return point.distanceToSqr(rayOrigin.add(rayDirection.scale(projection)));
    }

    private record RayResult(double distanceSquared) {
    }
}
