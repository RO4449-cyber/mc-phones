package com.mcphones.mixin;

import com.mcphones.client.Poses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On FaceTime, puts a phone in the empty hand that's held up, so everyone sees what you're doing. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL")
    )
    private void mcphones$faceTimePhone(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (Poses.poseOf(state.id) != Poses.FACETIME) {
            return;
        }

        HumanoidArm arm = Poses.faceTimeArm(state);
        boolean left = arm == HumanoidArm.LEFT;
        ItemStack held = left ? state.leftHandItemStack : state.rightHandItemStack;
        if (held != null && !held.isEmpty()) {
            return;
        }

        ItemStack phone = Poses.phoneFor(entity);
        Minecraft.getInstance().getItemModelResolver().updateForLiving(
            left ? state.leftHandItemState : state.rightHandItemState,
            phone,
            left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
            entity
        );
        if (left) {
            state.leftHandItemStack = phone;
        } else {
            state.rightHandItemStack = phone;
        }
    }
}
