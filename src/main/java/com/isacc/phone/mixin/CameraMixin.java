package com.isacc.phone.mixin;

import com.isacc.phone.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(net.minecraft.client.Camera.class)
public final class CameraMixin {
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float isaacphone$steerYaw(float yaw) {
        float[] steer = Camera.steer(yaw, this.xRot);
        return steer != null ? steer[0] : yaw;
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float isaacphone$steerPitch(float pitch) {
        float[] steer = Camera.steer(this.yRot, pitch);
        return steer != null ? steer[1] : pitch;
    }
}
