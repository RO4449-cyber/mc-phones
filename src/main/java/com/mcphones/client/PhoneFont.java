package com.mcphones.client;

import com.mcphones.MCPhones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class PhoneFont {
    public static final Identifier ID = MCPhones.id("phone");
    public static final Identifier STRONG = MCPhones.id("phone_strong");

    public static boolean active() {
        return false;
    }

    public static Font get() {
        return Minecraft.getInstance().font;
    }

    public static void reload(ResourceManager resources) {
    }

    private PhoneFont() {
    }
}
