package com.isacc.phone.client;

import com.isacc.phone.IsaacPhone;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class Keys {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(IsaacPhone.id("isaacphone"));
    public static final KeyMapping OPEN = new KeyMapping("key.isaacphone.open", Type.KEYSYM, 265, CATEGORY);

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
