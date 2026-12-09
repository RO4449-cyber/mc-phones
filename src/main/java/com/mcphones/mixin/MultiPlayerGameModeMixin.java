package com.mcphones.mixin;

import com.mcphones.client.PhoneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On a Paper/Spigot server the mod's phone item doesn't exist, so taking it from the creative
 * menu sends an item id the server can't read and you get kicked. Swap it for the server's phone.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "handleCreativeModeItemAdd", at = @At("HEAD"), cancellable = true)
    private void mcphones$add(ItemStack stack, int slot, CallbackInfo ci) {
        ItemStack safe = PhoneClient.forServer(stack);
        if (safe != stack) {
            ci.cancel();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && slot >= 0 && slot < mc.player.inventoryMenu.slots.size()) {
                mc.player.inventoryMenu.getSlot(slot).set(safe);
            }
            ((MultiPlayerGameMode)(Object)this).handleCreativeModeItemAdd(safe, slot);
        }
    }

    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true)
    private void mcphones$drop(ItemStack stack, CallbackInfo ci) {
        ItemStack safe = PhoneClient.forServer(stack);
        if (safe != stack) {
            ci.cancel();
            ((MultiPlayerGameMode)(Object)this).handleCreativeModeItemDrop(safe);
        }
    }
}
