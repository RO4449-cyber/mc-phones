package com.isacc.phone.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;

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
    }

    private ClientEvents() {
    }
}
