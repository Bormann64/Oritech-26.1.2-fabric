package rearth.oritech.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Fabric renderer for the two permanent cables between Energy Transmission Poles. */
public final class FabricEnergyTransmissionPoleCableRenderer implements
        BlockEntityRenderer<EnergyTransmissionPoleBlockEntity,
                FabricEnergyTransmissionPoleCableRenderer.CableRenderState> {

    private static final Identifier CABLE_TEXTURE =
            Identifier.withDefaultNamespace("textures/block/white_concrete.png");
    private static final int CABLE_SEGMENT_COUNT = 12;
    private static final float CABLE_THICKNESS = 0.05F;

    public FabricEnergyTransmissionPoleCableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public CableRenderState createRenderState() {
        return new CableRenderState();
    }

    @Override
    public void extractRenderState(
            EnergyTransmissionPoleBlockEntity blockEntity,
            CableRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                blockEntity, state, partialTick, cameraPosition, breakProgress);

        state.cables.clear();
        if (blockEntity.isRemoved()) return;

        var connections = blockEntity.getConnections();
        if (connections.isEmpty()) return;

        BlockPos cameraBlockPos = BlockPos.containing(
                Mth.floor(cameraPosition.x),
                Mth.floor(cameraPosition.y),
                Mth.floor(cameraPosition.z));
        BlockPos ownPos = blockEntity.getBlockPos();
        long ownDistance = ownPos.distSqr(cameraBlockPos);
        Vec3 localOrigin = new Vec3(ownPos.getX(), ownPos.getY(), ownPos.getZ());

        for (EnergyTransmissionPoleBlockEntity.ConnectionTarget target : connections) {
            if (target == null) continue;

            // Each connection is rendered by the nearer pole only, avoiding duplicate geometry.
            if (target.pos().distSqr(cameraBlockPos) < ownDistance) continue;

            FabricCableMath.CablePair pair = FabricCableMath.createCablePair(
                    ownPos, blockEntity.getFacingForMultiblock(),
                    target.pos(), target.facing());

            state.cables.add(new CableData(
                    pair.firstStart().subtract(localOrigin),
                    pair.firstEnd().subtract(localOrigin),
                    CABLE_THICKNESS));
            state.cables.add(new CableData(
                    pair.secondStart().subtract(localOrigin),
                    pair.secondEnd().subtract(localOrigin),
                    CABLE_THICKNESS));
        }
    }

    @Override
    public void submit(
            CableRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState) {
        if (state.cables.isEmpty()) return;

        poseStack.pushPose();
        poseStack.translate(0.0, 0.35, 0.0);
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(CABLE_TEXTURE), (pose, consumer) -> {
            for (CableData cable : state.cables) {
                PoseStack localStack = new PoseStack();
                localStack.last().pose().set(pose.pose());
                localStack.last().normal().set(pose.normal());
                renderHangingCable(localStack, consumer, cable.start(), cable.end(),
                        cable.thickness(), state.lightCoords);
            }
        });
        poseStack.popPose();
    }

    private static void renderHangingCable(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 end,
            float thickness,
            int packedLight) {
        poseStack.pushPose();

        Vec3 previousPoint = start;
        for (int segment = 0; segment < CABLE_SEGMENT_COUNT; segment++) {
            float t = (float) (segment + 1) / CABLE_SEGMENT_COUNT;
            Vec3 nextPoint = FabricCableMath.getAt(start, end, t);
            Vec3 drawDelta = nextPoint.subtract(previousPoint).scale(1.02);
            drawSegment(poseStack, consumer, previousPoint, drawDelta, thickness, packedLight);
            previousPoint = nextPoint;
        }

        poseStack.popPose();
    }

    private static void drawSegment(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 delta,
            float thickness,
            int packedLight) {
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);

        double xzLength = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yRotation = (float) (-Math.atan2(-delta.x, delta.z));
        float xRotation = (float) (-Math.atan2(delta.y, xzLength));
        poseStack.mulPose(Axis.YP.rotation(yRotation));
        poseStack.mulPose(Axis.XP.rotation(xRotation + (float) (Math.PI / 2.0)));

        float length = (float) delta.length();
        float radius = thickness;
        PoseStack.Pose pose = poseStack.last();

        // Front, back, left and right faces of the narrow cable prism.
        addVertex(consumer, pose, -radius, 0, radius, 0, 0, 0, 0, 1, packedLight);
        addVertex(consumer, pose, radius, 0, radius, 1, 0, 0, 0, 1, packedLight);
        addVertex(consumer, pose, radius, length, radius, 1, 1, 0, 0, 1, packedLight);
        addVertex(consumer, pose, -radius, length, radius, 0, 1, 0, 0, 1, packedLight);

        addVertex(consumer, pose, radius, 0, -radius, 0, 0, 0, 0, -1, packedLight);
        addVertex(consumer, pose, -radius, 0, -radius, 1, 0, 0, 0, -1, packedLight);
        addVertex(consumer, pose, -radius, length, -radius, 1, 1, 0, 0, -1, packedLight);
        addVertex(consumer, pose, radius, length, -radius, 0, 1, 0, 0, -1, packedLight);

        addVertex(consumer, pose, -radius, 0, -radius, 0, 0, -1, 0, 0, packedLight);
        addVertex(consumer, pose, -radius, 0, radius, 1, 0, -1, 0, 0, packedLight);
        addVertex(consumer, pose, -radius, length, radius, 1, 1, -1, 0, 0, packedLight);
        addVertex(consumer, pose, -radius, length, -radius, 0, 1, -1, 0, 0, packedLight);

        addVertex(consumer, pose, radius, 0, radius, 0, 0, 1, 0, 0, packedLight);
        addVertex(consumer, pose, radius, 0, -radius, 1, 0, 1, 0, 0, packedLight);
        addVertex(consumer, pose, radius, length, -radius, 1, 1, 1, 0, 0, packedLight);
        addVertex(consumer, pose, radius, length, radius, 0, 1, 1, 0, 0, packedLight);

        poseStack.popPose();
    }

    private static void addVertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            int packedLight) {
        consumer.addVertex(pose.pose(), x, y, z)
                .setColor(50, 50, 50, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, nx, ny, nz);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(EnergyTransmissionPoleBlockEntity blockEntity) {
        return AABB.INFINITE;
    }

    public static final class CableRenderState extends BlockEntityRenderState {
        private final List<CableData> cables = new ArrayList<>();
    }

    private record CableData(Vec3 start, Vec3 end, float thickness) {
    }
}
