package com.isacc.phone.mixin;

import com.isacc.phone.client.Camera;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(net.minecraft.client.Camera.class)
public final class CameraMixin {
    @Shadow
    private float xRot;

    @Unique
    @Nullable
    private float[] isaacphone$steered;

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float isaacphone$steerYaw(float yaw) {
        this.isaacphone$steered = Camera.steer(yaw, this.xRot);
        return this.isaacphone$steered != null ? this.isaacphone$steered[0] : yaw;
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float isaacphone$steerPitch(float pitch) {
        float[] steered = this.isaacphone$steered;
        this.isaacphone$steered = null;
        return steered != null ? steered[1] : pitch;
    }
}
