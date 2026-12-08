package com.mcphones.item;

import com.mcphones.MCPhones;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public final class ModItems {
    public static final ResourceKey<Item> PHONE_KEY = ResourceKey.create(Registries.ITEM, MCPhones.id("phone"));
    public static final Item PHONE = Registry.register(
        BuiltInRegistries.ITEM,
        PHONE_KEY,
        new PhoneItem(new Properties().setId(PHONE_KEY).stacksTo(1))
    );
    static {
        // Worlds saved before the rename to MC Phones hold "isaacphone:phone" items.
        BuiltInRegistries.ITEM.addAlias(net.minecraft.resources.Identifier.fromNamespaceAndPath(com.mcphones.Legacy.OLD_ID, "phone"), MCPhones.id("phone"));
    }

    public static final TagKey<Item> PHONES = TagKey.create(Registries.ITEM, MCPhones.id("phones"));

    public static void register() {
        // triggers static init
    }

    private ModItems() {
    }
}
