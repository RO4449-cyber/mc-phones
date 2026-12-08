package com.mcphones.mixin;

import com.mcphones.client.Camera;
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
    private float[] mcphones$steered;

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float mcphones$steerYaw(float yaw) {
        this.mcphones$steered = Camera.steer(yaw, this.xRot);
        return this.mcphones$steered != null ? this.mcphones$steered[0] : yaw;
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float mcphones$steerPitch(float pitch) {
        float[] steered = this.mcphones$steered;
        this.mcphones$steered = null;
        return steered != null ? steered[1] : pitch;
    }
}
