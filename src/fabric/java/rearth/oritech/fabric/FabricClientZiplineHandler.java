package rearth.oritech.fabric;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Client-side cable riding movement, ported from the original Oritech zipline controller. */
public final class FabricClientZiplineHandler {
    public static final float HANG_OFFSET = 1.65F;
    private static final float DRAG = 0.97F;
    private static final float GRAVITY_FORCE = 0.1F;

    // Defaults match OritechClientConfig. A Fabric client config is a separate follow-up.
    private static final float MAX_SPEED = 8.0F;
    private static final float ACCELERATION = 0.1F;
    private static final boolean AUTO_JUMP = true;
    private static final boolean SWITCH_CAMERA = true;

    private static boolean active;
    private static final Set<Integer> REMOTE_ZIPLINING_PLAYERS = new HashSet<>();
    private static Vec3 startPos;
    private static Vec3 endPos;
    private static Vec3 parallelStart;
    private static Vec3 parallelEnd;
    private static float progress;
    private static float currentSpeed;
    private static double totalDistance;
    private static CameraType previousCamera;

    private FabricClientZiplineHandler() {
    }

    /** Client-only wrench air-use callback registered by the client entrypoint. */
    public static InteractionResult handleWrenchUse(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) return InteractionResult.PASS;
        FabricClientCableFinder.CableHit hit = FabricClientCableFinder.findLookedAtCable(player, 6.0F);
        if (hit == null) return InteractionResult.PASS;
        start(hit.selectedStart(), hit.selectedEnd(),
                hit.parallelStart(), hit.parallelEnd(), player.getSpeed() * 3.0F);
        return active ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static boolean isActive() {
        return active;
    }

    /** Returns the authoritative local state or the last server-synced state for a remote player. */
    public static boolean isZiplining(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == player.getId()) return active;
        return REMOTE_ZIPLINING_PLAYERS.contains(player.getId());
    }

    public static void setRemoteZiplining(int entityId, boolean ziplining) {
        if (ziplining) REMOTE_ZIPLINING_PLAYERS.add(entityId);
        else REMOTE_ZIPLINING_PLAYERS.remove(entityId);
    }

    public static void clearRemoteZipliners() {
        REMOTE_ZIPLINING_PLAYERS.clear();
    }

    public static Vec3 getStartPos() {
        return startPos;
    }

    public static Vec3 getEndPos() {
        return endPos;
    }

    public static Vec3 getParallelStart() {
        return parallelStart;
    }

    public static Vec3 getParallelEnd() {
        return parallelEnd;
    }

    public static void start(Vec3 start, Vec3 end, Vec3 parallelStart, Vec3 parallelEnd, float initialSpeed) {
        if (active || start == null || end == null) return;

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) return;

        totalDistance = start.distanceTo(end);
        if (totalDistance < 1.0E-4) return;

        active = true;
        startPos = start;
        endPos = end;
        FabricClientZiplineHandler.parallelStart = parallelStart;
        FabricClientZiplineHandler.parallelEnd = parallelEnd;

        Vec3 searchPos = player.position().add(0.0, HANG_OFFSET, 0.0);
        progress = calculateClosestProgress(start, end, searchPos);

        Vec3 cableDirection = end.subtract(start).normalize();
        currentSpeed = cableDirection.dot(player.getLookAngle()) < 0.0
                ? -initialSpeed : initialSpeed;
        if (currentSpeed == 0.0F) currentSpeed = 0.15F;

        previousCamera = minecraft.options.getCameraType();
        if (SWITCH_CAMERA && previousCamera == CameraType.FIRST_PERSON) {
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }

        Vec3 ropePosition = FabricCableMath.getAt(startPos, endPos, progress);
        Vec3 initialPosition = ropePosition.add(0.0, -HANG_OFFSET, 0.0);
        player.setPos(initialPosition.x, initialPosition.y, initialPosition.z);
        player.setDeltaMovement(player.getLookAngle().scale(currentSpeed));
    }

    private static float calculateClosestProgress(Vec3 start, Vec3 end, Vec3 targetPosition) {
        double bestDistanceSquared = Double.MAX_VALUE;
        float bestProgress = 0.0F;
        int steps = (int) start.distanceTo(end) + 1;

        for (int i = 0; i <= steps; i++) {
            float candidate = (float) i / steps;
            Vec3 point = FabricCableMath.getAt(start, end, candidate);
            double distanceSquared = point.distanceToSqr(targetPosition);
            if (distanceSquared < bestDistanceSquared) {
                bestDistanceSquared = distanceSquared;
                bestProgress = candidate;
            }
        }
        return bestProgress;
    }

    /** Called once at the end of every client tick while the local player is riding. */
    public static void onClientTick() {
        if (!active) return;

        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || !player.isAlive()
                || !(player.getMainHandItem().getItem() instanceof OritechFabricWrench)) {
            dismount(false);
            return;
        }

        ClientPlayNetworking.send(new ZiplinePlayerUsePayload());

        if (player.isShiftKeyDown()) {
            dismount(false);
            return;
        }
        if (player.isJumping()) {
            dismount(true);
            return;
        }

        int directionMultiplier = 1;
        Vec3 cableDirection = endPos.subtract(startPos).normalize();
        if (cableDirection.dot(player.getLookAngle()) < 0.0) {
            directionMultiplier = -1;
        }

        float forwardInput = minecraft.player.input.getMoveVector().y;
        if (forwardInput > 0.1F) {
            currentSpeed += ACCELERATION * directionMultiplier;
        } else if (forwardInput < -0.1F) {
            currentSpeed -= ACCELERATION * directionMultiplier;
        }

        float nextProgress = Mth.clamp(progress + 0.01F, 0.0F, 1.01F);
        Vec3 currentCablePoint = FabricCableMath.getAt(startPos, endPos, progress);
        Vec3 nextCablePoint = FabricCableMath.getAt(startPos, endPos, nextProgress);
        Vec3 tangent = nextCablePoint.subtract(currentCablePoint).normalize();
        currentSpeed -= (float) (tangent.y * GRAVITY_FORCE);
        currentSpeed *= DRAG;
        currentSpeed = Mth.clamp(currentSpeed, -MAX_SPEED, MAX_SPEED);

        progress += (float) (currentSpeed / totalDistance);
        if (progress >= 1.0F) {
            progress = 1.0F;
            dismount(true);
            return;
        }
        if (progress <= 0.0F) {
            progress = 0.0F;
            currentSpeed = 0.0F;
            dismount(true);
            return;
        }

        Vec3 ropePosition = FabricCableMath.getAt(startPos, endPos, progress);
        Vec3 nextPlayerPosition = ropePosition.add(0.0, -HANG_OFFSET, 0.0);

        if (AUTO_JUMP && Math.abs(currentSpeed) > 0.6F) {
            double blocksRemaining = (1.0 - progress) * totalDistance;
            if (directionMultiplier < 0) blocksRemaining = progress * totalDistance;

            double ejectDistance = 1.5 + Math.abs(currentSpeed) * 3.0;
            if (blocksRemaining < ejectDistance) {
                dismount(false);
                Vec3 currentVelocity = player.getDeltaMovement();
                player.setPos(nextPlayerPosition.x, nextPlayerPosition.y + 1.0, nextPlayerPosition.z);
                player.setDeltaMovement(currentVelocity.x * 1.2,
                        (currentVelocity.y > 0.0 ? currentVelocity.y * 1.2 : 0.0) + 0.7,
                        currentVelocity.z * 1.2);
                playWooshSound(player);
                return;
            }
        }

        Vec3 oldPosition = player.position();
        Vec3 velocity = nextPlayerPosition.subtract(oldPosition);
        var bounds = player.getDimensions(Pose.STANDING)
                .makeBoundingBox(nextPlayerPosition).deflate(0.1);
        if (!player.level().noCollision(player, bounds)) {
            dismount(false);
            return;
        }

        player.setPos(nextPlayerPosition.x, nextPlayerPosition.y, nextPlayerPosition.z);
        player.setDeltaMovement(velocity);
        player.resetFallDistance();
    }

    public static void dismount(boolean jump) {
        if (!active) return;
        active = false;

        Minecraft minecraft = Minecraft.getInstance();
        if (previousCamera != null && SWITCH_CAMERA) {
            minecraft.options.setCameraType(previousCamera);
        }
        previousCamera = null;

        Player player = minecraft.player;
        if (player == null) return;

        if (jump) {
            Vec3 velocity = player.getDeltaMovement();
            Vec3 position = player.position();
            player.setPos(position.x, position.y + 1.0, position.z);
            player.setDeltaMovement(velocity.x * 1.5,
                    velocity.y * 1.2F + 0.6F, velocity.z * 1.5);
            playWooshSound(player);
        } else {
            player.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5F, 1.5F);
        }

        Vec3 particlePosition = player.position();
        Vec3 particleVelocity = player.getDeltaMovement();
        var random = player.level().getRandom();
        player.level().addParticle(ParticleTypes.GUST,
                particlePosition.x, particlePosition.y + 0.3, particlePosition.z,
                particleVelocity.x + random.nextFloat() * 0.3,
                particleVelocity.y + random.nextFloat() * 0.3,
                particleVelocity.z + random.nextFloat() * 0.3);
    }

    private static void playWooshSound(Player player) {
        player.playSound(SoundEvents.BAT_TAKEOFF, 2.0F, 2.0F);
    }
}
