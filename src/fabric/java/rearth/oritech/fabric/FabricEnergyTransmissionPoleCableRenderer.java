package rearth.oritech.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

import java.util.ArrayList;
import java.util.List;

/** Renders the two hanging conductors between loaded Energy Transmission Poles. */
public final class FabricEnergyTransmissionPoleCableRenderer {
    private static final int SEARCH_RADIUS = 256;
    private static final int SEGMENT_COUNT = 12;
    private static final float CABLE_THICKNESS = 0.05F;
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final Identifier CABLE_TEXTURE =
            Identifier.withDefaultNamespace("textures/block/white_concrete.png");

    private FabricEnergyTransmissionPoleCableRenderer() {
    }

    public static void render(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        var camera = minecraft.gameRenderer.getMainCamera();
        if (level == null || camera == null) return;

        Vec3 cameraPosition = camera.position();
        BlockPos cameraBlock = BlockPos.containing(
                cameraPosition.x, cameraPosition.y, cameraPosition.z);
        BlockPos min = BlockPos.containing(cameraPosition.add(
                -SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS));
        BlockPos max = BlockPos.containing(cameraPosition.add(
                SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS));

        List<EnergyTransmissionPoleBlockEntity> poles = new ArrayList<>();
        for (int chunkX = min.getX() >> 4; chunkX <= max.getX() >> 4; chunkX++) {
            for (int chunkZ = min.getZ() >> 4; chunkZ <= max.getZ() >> 4; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) continue;
                for (var blockEntity : level.getChunk(chunkX, chunkZ).getBlockEntities().values()) {
                    if (blockEntity instanceof EnergyTransmissionPoleBlockEntity pole
                            && pole.getBlockPos().distSqr(cameraBlock)
                            < (double) SEARCH_RADIUS * SEARCH_RADIUS
                            && !pole.getConnections().isEmpty()) {
                        poles.add(pole);
                    }
                }
            }
        }
        if (poles.isEmpty()) return;

        PoseStack basePose = context.poseStack();
        if (basePose == null) return;
        var renderType = RenderTypes.entitySolid(CABLE_TEXTURE);
        VertexConsumer consumer = context.bufferSource().getBuffer(renderType);
        PoseStack cablePose = new PoseStack();
        cablePose.last().pose().set(basePose.last().pose());
        cablePose.last().normal().set(basePose.last().normal());

        for (EnergyTransmissionPoleBlockEntity pole : poles) {
            BlockPos polePos = pole.getBlockPos();
            double poleDistance = polePos.distSqr(cameraBlock);
            for (EnergyTransmissionPoleBlockEntity.ConnectionTarget target : pole.getConnections()) {
                if (target == null || target.pos().distSqr(cameraBlock) < poleDistance) continue;

                FabricCableMath.CablePair pair = FabricCableMath.createCablePair(
                        polePos, pole.getFacingForMultiblock(), target.pos(), target.facing());
                renderHangingCable(cablePose, consumer,
                        pair.firstStart().subtract(cameraPosition),
                        pair.firstEnd().subtract(cameraPosition), CABLE_THICKNESS);
                renderHangingCable(cablePose, consumer,
                        pair.secondStart().subtract(cameraPosition),
                        pair.secondEnd().subtract(cameraPosition), CABLE_THICKNESS);
            }
        }

        context.bufferSource().endBatch(renderType);
    }

    private static void renderHangingCable(
            PoseStack poseStack, VertexConsumer consumer,
            Vec3 start, Vec3 end, float thickness) {
        Vec3 totalOffset = end.subtract(start);
        float totalLength = (float) totalOffset.length();
        int segments = SEGMENT_COUNT;
        double sag = Math.min(totalLength * 0.05, 4.0);
        Vec3 current = start;

        for (int i = 0; i < segments; i++) {
            float t = (float) (i + 1) / segments;
            Vec3 next = start.add(totalOffset.scale(t));
            next = next.add(0.0, -sag * 4.0 * t * (1.0 - t), 0.0);
            drawSegment(poseStack, consumer, current, next.subtract(current).scale(1.02), thickness);
            current = next;
        }
    }

    private static void drawSegment(
            PoseStack poseStack, VertexConsumer consumer, Vec3 start, Vec3 delta, float thickness) {
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);

        double horizontalLength = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) -Math.atan2(-delta.x, delta.z);
        float pitch = (float) -Math.atan2(delta.y, horizontalLength);
        poseStack.mulPose(Axis.YP.rotation(yaw));
        poseStack.mulPose(Axis.XP.rotation(pitch + (float) (Math.PI / 2.0)));

        float length = (float) delta.length();
        float radius = thickness;
        PoseStack.Pose pose = poseStack.last();

        addVertex(consumer, pose, -radius, 0, radius, 0, 0, 0, 0, 1);
        addVertex(consumer, pose, radius, 0, radius, 1, 0, 0, 0, 1);
        addVertex(consumer, pose, radius, length, radius, 1, 1, 0, 0, 1);
        addVertex(consumer, pose, -radius, length, radius, 0, 1, 0, 0, 1);

        addVertex(consumer, pose, radius, 0, -radius, 0, 0, 0, 0, -1);
        addVertex(consumer, pose, -radius, 0, -radius, 1, 0, 0, 0, -1);
        addVertex(consumer, pose, -radius, length, -radius, 1, 1, 0, 0, -1);
        addVertex(consumer, pose, radius, length, -radius, 0, 1, 0, 0, -1);

        addVertex(consumer, pose, -radius, 0, -radius, 0, 0, -1, 0, 0);
        addVertex(consumer, pose, -radius, 0, radius, 1, 0, -1, 0, 0);
        addVertex(consumer, pose, -radius, length, radius, 1, 1, -1, 0, 0);
        addVertex(consumer, pose, -radius, length, -radius, 0, 1, -1, 0, 0);

        addVertex(consumer, pose, radius, 0, radius, 0, 0, 1, 0, 0);
        addVertex(consumer, pose, radius, 0, -radius, 1, 0, 1, 0, 0);
        addVertex(consumer, pose, radius, length, -radius, 1, 1, 1, 0, 0);
        addVertex(consumer, pose, radius, length, radius, 0, 1, 1, 0, 0);

        poseStack.popPose();
    }

    private static void addVertex(
            VertexConsumer consumer, PoseStack.Pose pose,
            float x, float y, float z, float u, float v,
            float nx, float ny, float nz) {
        consumer.addVertex(pose.pose(), x, y, z)
                .setColor(50, 50, 50, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
