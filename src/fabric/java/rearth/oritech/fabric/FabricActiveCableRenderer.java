package rearth.oritech.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws the selected cable pair while the local player is riding a zipline. */
public final class FabricActiveCableRenderer {
    private static final Identifier CABLE_TEXTURE =
            Identifier.withDefaultNamespace("textures/block/white_concrete.png");
    private static final float CABLE_THICKNESS = 0.048F;
    private static final int FULL_BRIGHT = 0x00F000F0;

    private FabricActiveCableRenderer() {
    }

    public static void render(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || !FabricClientZiplineHandler.isActive()) return;

        Vec3 start = FabricClientZiplineHandler.getStartPos();
        Vec3 end = FabricClientZiplineHandler.getEndPos();
        if (start == null || end == null) return;

        var camera = minecraft.gameRenderer.getMainCamera();
        if (camera == null) return;
        Vec3 cameraPosition = camera.position();

        PoseStack basePose = context.poseStack();
        if (basePose == null) return;

        var renderType = RenderTypes.entitySolid(CABLE_TEXTURE);
        VertexConsumer consumer = context.bufferSource().getBuffer(renderType);
        PoseStack cablePose = new PoseStack();
        cablePose.last().pose().set(basePose.last().pose());
        cablePose.last().normal().set(basePose.last().normal());

        renderHangingCable(cablePose, consumer,
                start.subtract(cameraPosition), end.subtract(cameraPosition), CABLE_THICKNESS);

        Vec3 parallelStart = FabricClientZiplineHandler.getParallelStart();
        Vec3 parallelEnd = FabricClientZiplineHandler.getParallelEnd();
        if (parallelStart != null && parallelEnd != null) {
            renderHangingCable(cablePose, consumer,
                    parallelStart.subtract(cameraPosition), parallelEnd.subtract(cameraPosition),
                    CABLE_THICKNESS);
        }

        context.bufferSource().endBatch(renderType);
    }

    private static void renderHangingCable(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 end,
            float thickness) {
        float totalLength = (float) start.distanceTo(end);
        int segments = Mth.clamp((int) totalLength, 8, 48);

        Vec3 previousPoint = start;
        for (int index = 0; index < segments; index++) {
            float t = (float) (index + 1) / segments;
            Vec3 nextPoint = FabricCableMath.getAt(start, end, t);
            drawSegment(poseStack, consumer, previousPoint,
                    nextPoint.subtract(previousPoint), thickness);
            previousPoint = nextPoint;
        }
    }

    private static void drawSegment(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 delta,
            float thickness) {
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);
        poseStack.translate(0.0, 0.35, 0.0);

        double horizontalLength = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yRotation = (float) (-Math.atan2(-delta.x, delta.z));
        float xRotation = (float) (-Math.atan2(delta.y, horizontalLength));
        poseStack.mulPose(Axis.YP.rotation(yRotation));
        poseStack.mulPose(Axis.XP.rotation(xRotation + (float) (Math.PI / 2.0)));

        float length = (float) delta.length() * 1.02F;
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
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz) {
        consumer.addVertex(pose.pose(), x, y, z)
                .setColor(50, 50, 50, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, nx, ny, nz);
    }
}
