package com.isacc.phone.mixin;

import com.isacc.phone.client.Camera;
import com.isacc.phone.client.Video;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public final class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void isaacphone$getFov(net.minecraft.client.Camera camera, float partialTick, boolean useFOVSetting, CallbackInfoReturnable<Float> cir) {
        if (useFOVSetting) {
            cir.setReturnValue((float)Camera.fov(cir.getReturnValue()));
        }
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void isaacphone$renderItemInHand(float partialTick, boolean sleeping, Matrix4f projection, CallbackInfo ci) {
        if (Camera.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void isaacphone$renderLevel(DeltaTracker delta, CallbackInfo ci) {
        Camera.afterLevel(delta.getGameTimeDeltaPartialTick(false));
        Video.afterLevel();
    }
}
