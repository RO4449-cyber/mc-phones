package com.isacc.phone.mixin;

import com.isacc.phone.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public final class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void isaacphone$onScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (Minecraft.getInstance().screen == null && Camera.scrolled(yOffset)) {
            ci.cancel();
        }
    }
}
