package com.mcphones.server;

import com.mcphones.data.PhoneData;
import com.mcphones.voice.Voice;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ServerEvents {
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            PhoneData.get(server).seen(player.getUUID());
            PhoneService.hello(player);
            News.welcome(player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            PhoneData.get(server).seen(player.getUUID());
            Calls.leave(player);
            Voicemails.forget(player.getUUID());
            Notes.forget(player.getUUID());
            Images.forget(player.getUUID());
            Cameras.forget(player.getUUID());
            PhoneService.forget(player.getUUID());
            Live.forget(player.getUUID());
            Swaps.forget(player.getUUID());
            ServerApps.forget(player.getUUID());
        });

        EntityTrackingEvents.START_TRACKING.register((trackedEntity, player) -> {
            Cameras.tracking(player, trackedEntity);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            Cameras.forget(newPlayer.getUUID());
        });

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            Cameras.forget(player.getUUID());
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Calls.tick(server);
            Voicemails.tick(server);
            Notes.tick(server);
            Images.tick(server);
            Live.tick(server);
            Lost.tick(server);
            Games.tick(server);
            Admin.tick();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            PhoneCommand.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STARTING.register(com.mcphones.Legacy::world);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Voice.server(server);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Admin.flush();
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Calls.reset();
            Voicemails.reset();
            Notes.reset();
            Images.reset();
            Cameras.reset();
            Live.reset();
            Lost.reset();
            Swaps.reset();
            Games.reset();
            Voice.server(null);
        });
    }

    private ServerEvents() {
    }
}
