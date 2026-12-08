package com.mcphones.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

public final class ClientEvents {
    public static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player != null) {
                Camera.tick();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null) {
                while (Keys.OPEN.consumeClick()) {
                    if (Camera.active()) {
                        Camera.close(true);
                    } else if (!Keys.clashes(mc.player)) {
                        PhoneClient.open();
                    }
                }
                // FaceTime / call controls that work while you walk around with the phone closed.
                while (Keys.HANG_UP.consumeClick()) {
                    if (PhoneClient.call.active()) {
                        PhoneClient.act(com.mcphones.net.ActionPacket.Op.HANG_UP);
                    }
                }
                while (Keys.MUTE.consumeClick()) {
                    if (PhoneClient.call.state() == com.mcphones.server.Calls.State.LIVE) {
                        PhoneClient.act(com.mcphones.net.ActionPacket.Op.MIC, PhoneClient.call.mic() == 1 ? "0" : "1");
                    }
                }
                PhoneClient.tick();
                CallSound.tick();
                Faces.tick();
                Video.tick();
                Poses.tick();
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Camera.reset();
            Video.reset();
            Poses.reset();
            PhoneClient.reset();
            CallSound.reset();
            Faces.reset();
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClientSide()) {
                ItemStack stack = player.getItemInHand(hand);
                if (PhoneClient.isPaperPhone(stack)) {
                    PhoneClient.open();
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });
    }

    private ClientEvents() {
    }
}
