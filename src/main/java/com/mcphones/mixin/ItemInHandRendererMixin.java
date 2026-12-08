package com.mcphones.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mcphones.client.Poses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** First person: on FaceTime your phone shows in your empty offhand while you walk around. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack mcphones$faceTimeOffhand(ItemStack stack, @Local(argsOnly = true) InteractionHand hand) {
        if (hand == InteractionHand.OFF_HAND && stack.isEmpty() && Poses.faceTimeLocal() && Minecraft.getInstance().player != null) {
            return Poses.phoneFor(Minecraft.getInstance().player);
        }

        return stack;
    }
}
