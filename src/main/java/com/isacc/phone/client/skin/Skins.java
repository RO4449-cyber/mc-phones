package com.isacc.phone.client.skin;

import com.isacc.phone.IsaacPhone;
import com.isacc.phone.item.PhoneItem;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class Skins {
    private static final Map<Identifier, PhoneSkin> SKINS = new ConcurrentHashMap<>();
    public static final PhoneSkin MODERN = register(new PhoneSkin(IsaacPhone.id("modern")));

    public static PhoneSkin register(PhoneSkin skin) {
        SKINS.put(skin.id(), skin);
        return skin;
    }

    public static PhoneSkin get(@Nullable Identifier id) {
        return id == null ? current() : SKINS.getOrDefault(id, MODERN);
    }

    @Nullable
    private static Identifier of(ItemStack stack) {
        return stack.getItem() instanceof PhoneItem phone ? phone.skin() : null;
    }

    public static PhoneSkin current() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return MODERN;
        } else {
            Identifier id = of(player.getMainHandItem());
            if (id == null) {
                id = of(player.getOffhandItem());
            }

            Inventory inv = player.getInventory();

            for (int i = 0; id == null && i < inv.getContainerSize(); i++) {
                id = of(inv.getItem(i));
            }

            return id == null ? MODERN : SKINS.getOrDefault(id, MODERN);
        }
    }

    private Skins() {
    }
}
