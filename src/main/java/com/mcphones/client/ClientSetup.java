package com.mcphones.client;

import com.mcphones.MCPhones;
import com.mcphones.net.ClientNet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        java.nio.file.Path game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
        com.mcphones.Legacy.move(game.resolve(com.mcphones.Legacy.OLD_ID), game.resolve(MCPhones.MODID));
        ClientConfig.SPEC.load();
        ClientNet.register();
        ClientEvents.register();
        KeyBindingHelper.registerKeyBinding(Keys.OPEN);
        KeyBindingHelper.registerKeyBinding(Keys.HANG_UP);
        KeyBindingHelper.registerKeyBinding(Keys.MUTE);

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
            MCPhones.id("client_assets"),
            (ResourceManagerReloadListener) resources -> {
                PhoneLang.reload();
                PhoneFont.reload(resources);
                Ink.reload(resources);
                CameraFx.reload();
            }
        );

        HudElementRegistry.addLast(MCPhones.id("call"), (g, delta) -> {
            if (!Camera.active()) {
                Hud.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
            }
        });
        HudElementRegistry.addLast(MCPhones.id("waypoint"), (g, delta) -> {
            if (!Camera.active()) {
                Waypoint.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
            }
        });
        HudElementRegistry.addLast(MCPhones.id("camera"), (g, delta) -> {
            Camera.late();
            Video.late();
            Camera.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
        });
    }
}
