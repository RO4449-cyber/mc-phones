package com.mcphones.client;

import com.mcphones.MCPhones;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class Keys {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(MCPhones.id("mcphones"));
    public static final KeyMapping OPEN = new KeyMapping("key.mcphones.open", Type.KEYSYM, 265, CATEGORY);

    public static boolean clashes(Player player) {
        if (!player.isPassenger()) {
            return false;
        } else {
            for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
                if (other != OPEN && !other.isUnbound() && other.same(OPEN)) {
                    return true;
                }
            }
            return false;
        }
    }

    private Keys() {
    }
}
