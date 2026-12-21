package rearth.oritech.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Renders the original moving-item effect inside transparent Oritech Item Pipes. */
public final class FabricItemPipeTransferRenderer implements
        BlockEntityRenderer<ItemPipeBlockEntity, FabricItemPipeTransferRenderer.PipeRenderState> {

    public FabricItemPipeTransferRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /**
     * A travelling item can be anywhere along the connected pipe network, not
     * just inside the source interface block. Match the original NeoForge
     * renderer's unbounded render region so distant path segments are not culled.
     */
    @Override
    public AABB getRenderBoundingBox(ItemPipeBlockEntity blockEntity) {
        return AABB.INFINITE;
    }

    @Override
    public PipeRenderState createRenderState() {
        return new PipeRenderState();
    }

    @Override
    public void extractRenderState(
            ItemPipeBlockEntity entity,
            PipeRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                entity, state, partialTick, cameraPosition, breakProgress);

        state.activeItems.clear();
        if (!entity.getBlockState().is(OritechFabricContent.TRANSPARENT_ITEM_PIPE_CONNECTION_BLOCK)) return;
        if (entity.getLevel() == null || entity.getActiveTransfers().isEmpty()) return;

        double time = entity.getLevel().getGameTime() + partialTick;
        List<ItemPipeBlockEntity.ActiveTransfer> completed = new ArrayList<>();

        for (ItemPipeBlockEntity.ActiveTransfer transfer : entity.getActiveTransfers()) {
            double age = time - transfer.startedAt();
            double neededTime = calculatePathLength(transfer.pathLength());
            double progress = age / neededTime;
            if (progress > 1.0) {
                completed.add(transfer);
                continue;
            }

            progress = sigmoidFitted(progress);
            double targetPathProgress = transfer.pathLength() * progress;
            int pathProgress = 0;
            BlockPos pathPosition = transfer.path().getFirst();
            Vec3 targetPosition = Vec3.ZERO;

            for (BlockPos segment : transfer.path()) {
                int segmentDistance = segment.distManhattan(pathPosition);
                if (pathProgress + segmentDistance < targetPathProgress) {
                    pathProgress += segmentDistance;
                    pathPosition = segment;
                } else {
                    double remainingDistance = targetPathProgress - pathProgress;
                    Vec3 targetOffset = Vec3.atLowerCornerOf(segment.subtract(pathPosition))
                            .normalize().scale(remainingDistance);
                    targetPosition = Vec3.atLowerCornerOf(pathPosition).add(targetOffset);
                    break;
                }
            }

            Vec3 offset = targetPosition.subtract(Vec3.atLowerCornerOf(entity.getBlockPos()));
            ItemStackRenderState resolvedState = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(
                    resolvedState, transfer.stack(), ItemDisplayContext.GUI,
                    entity.getLevel(), null, 0);
            state.activeItems.add(new RenderedItem(offset, resolvedState));
        }

        if (!completed.isEmpty()) entity.removeActiveTransfers(completed);
    }

    @Override
    public void submit(
            PipeRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState) {
        for (RenderedItem item : state.activeItems) {
            poseStack.pushPose();
            poseStack.translate(item.offset().x + 0.5, item.offset().y + 0.5, item.offset().z + 0.5);
            poseStack.scale(0.4f, 0.4f, 0.4f);
            poseStack.mulPose(Axis.YP.rotationDegrees(-140));
            poseStack.mulPose(Axis.XP.rotationDegrees(-30));
            item.itemState().submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    /** Uses the shared server/client duration formula from the pipe BlockEntity. */
    public static double calculatePathLength(int pathBlocksCount) {
        return ItemPipeBlockEntity.calculateVisualDuration(pathBlocksCount);
    }

    private static double sigmoidFitted(double value) {
        return sigmoid((value - 0.5) * 2.0) + 0.5;
    }

    private static double sigmoid(double value) {
        return value / (1.0 + Math.abs(value));
    }

    public static final class PipeRenderState extends BlockEntityRenderState {
        private final List<RenderedItem> activeItems = new ArrayList<>();
    }

    private record RenderedItem(Vec3 offset, ItemStackRenderState itemState) {
    }
}
