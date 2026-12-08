package com.mcphones.voice;

import com.mcphones.MCPhones;
import com.mcphones.client.PlasmoSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import su.plo.voice.api.server.PlasmoVoiceServer;

public final class PlasmoHook {
    public static void load() {
        try {
            PlasmoVoiceServer.getAddonsLoader().load(new PhoneAddon());
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                PlasmoSound.load();
            }
        } catch (Throwable var1) {
            MCPhones.LOG.warn("Couldn't hook into Plasmo Voice, calls will connect without audio", var1);
        }
    }

    private PlasmoHook() {
    }
}
