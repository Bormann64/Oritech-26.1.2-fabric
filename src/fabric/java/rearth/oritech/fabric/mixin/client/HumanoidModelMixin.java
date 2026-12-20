package rearth.oritech.fabric.mixin.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.fabric.ZiplineRenderState;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin<T extends HumanoidRenderState> {
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart rightLeg;
    @Shadow public ModelPart leftLeg;
    @Shadow public ModelPart head;
    @Shadow public ModelPart body;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL"))
    public void oritech$ziplineAnim(T state, CallbackInfo ci) {
        if (!(state instanceof ZiplineRenderState ziplineState) || !ziplineState.oritech$isZiplining()) return;

        float rightArmY = rightArm.y;
        float leftArmY = leftArm.y;

        // Raise the arms to grip the overhead cable and keep the wrench aligned horizontally.
        float armX = -2.9F;
        rightArm.xRot = armX;
        leftArm.xRot = armX;
        rightArm.zRot = 0.1F;
        leftArm.zRot = 0.05F;
        rightArm.yRot = 1.8F;
        leftArm.yRot = 0.3F;
        rightArm.y = rightArmY - 3.0F;
        leftArm.y = leftArmY - 3.0F;
        rightArm.yScale = 1.15F;
        leftArm.yScale = 1.15F;

        float legSwing = Mth.cos(state.ageInTicks * 0.2F) * 0.25F;
        float kneeBend = 0.4F;
        rightLeg.xRot = kneeBend + legSwing;
        leftLeg.xRot = kneeBend - legSwing;
        rightLeg.yRot = 0.0F;
        leftLeg.yRot = 0.0F;
        rightLeg.zRot = 0.0F;
        leftLeg.zRot = 0.0F;
        body.xRot = 0.1F;
    }
}
