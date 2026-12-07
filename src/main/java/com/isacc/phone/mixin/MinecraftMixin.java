package com.isacc.phone.mixin;

import com.isacc.phone.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public final class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void isaacphone$startAttack(CallbackInfoReturnable<Boolean> cir) {
        if (Camera.active()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void isaacphone$startUseItem(CallbackInfo ci) {
        if (Camera.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void isaacphone$setScreen(@Nullable Screen screen, CallbackInfo ci) {
        if (Camera.active() && screen instanceof PauseScreen) {
            ci.cancel();
            if (Minecraft.getInstance().isWindowActive()) {
                Camera.back();
            }
        }
    }
}
