package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.net.ClientNet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfig.SPEC.load();
        ClientNet.register();
        ClientEvents.register();
        KeyBindingHelper.registerKeyBinding(Keys.OPEN);

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(
            IsaacPhone.id("client_assets"),
            (ResourceManagerReloadListener) resources -> {
                PhoneLang.reload();
                PhoneFont.reload(resources);
                Ink.reload(resources);
                CameraFx.reload();
            }
        );

        HudElementRegistry.addLast(IsaacPhone.id("call"), (g, delta) -> {
            if (!Camera.active()) {
                Hud.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
            }
        });
        HudElementRegistry.addLast(IsaacPhone.id("waypoint"), (g, delta) -> {
            if (!Camera.active()) {
                Waypoint.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
            }
        });
        HudElementRegistry.addLast(IsaacPhone.id("camera"), (g, delta) -> {
            Camera.late();
            Video.late();
            Camera.render(g, delta.getGameTimeDeltaPartialTick(false), g.guiWidth(), g.guiHeight());
        });
    }
}
