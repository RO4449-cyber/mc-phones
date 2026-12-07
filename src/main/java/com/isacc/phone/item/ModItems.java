package com.isacc.phone.item;

import com.isacc.phone.IsaacPhone;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public final class ModItems {
    public static final ResourceKey<Item> PHONE_KEY = ResourceKey.create(Registries.ITEM, IsaacPhone.id("phone"));
    public static final Item PHONE = Registry.register(
        BuiltInRegistries.ITEM,
        PHONE_KEY,
        new PhoneItem(new Properties().setId(PHONE_KEY).stacksTo(1))
    );
    public static final TagKey<Item> PHONES = TagKey.create(Registries.ITEM, IsaacPhone.id("phones"));

    public static void register() {
        // triggers static init
    }

    private ModItems() {
    }
}
