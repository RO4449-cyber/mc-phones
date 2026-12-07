package com.isacc.phone;

import com.isacc.phone.item.ModItems;
import com.isacc.phone.net.Net;
import com.isacc.phone.server.ServerEvents;
import com.isacc.phone.voice.PlasmoHook;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import org.slf4j.Logger;

public class IsaacPhone implements ModInitializer {
    public static final String MODID = "isaacphone";
    public static final Logger LOG = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ModItems.register();
        Net.register();
        ServerEvents.register();
        // Touch server config so it loads on startup
        PhoneConfig.SPEC.load();

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            if (PhoneApi.basicPhoneEnabled()) {
                entries.accept(ModItems.PHONE);
            }
        });

        if (FabricLoader.getInstance().isModLoaded("plasmovoice")) {
            PlasmoHook.load();
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
