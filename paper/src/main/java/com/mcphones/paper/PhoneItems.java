package com.mcphones.paper;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class PhoneItems {
    public static final NamespacedKey PHONE_KEY = new NamespacedKey("mcphones", "phone");
    public static final NamespacedKey RECIPE_KEY = new NamespacedKey("mcphones", "phone_recipe");
    /** Phones made before the rename to MC Phones carry this key. */
    public static final NamespacedKey LEGACY_KEY = new NamespacedKey("isaacphone", "phone");

    public static ItemStack createPhone() {
        ItemStack stack = new ItemStack(Material.CLOCK, 1);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text("Phone", NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
            Component.text("Right-click or press Up Arrow to open", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
            Component.text("Right-click a player to swap numbers", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
        ));
        meta.setMaxStackSize(1);
        meta.setItemModel(PHONE_KEY);
        meta.getPersistentDataContainer().set(PHONE_KEY, PersistentDataType.BYTE, (byte)1);
        stack.setItemMeta(meta);
        return stack;
    }

    public static boolean isPhone(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        return meta != null
            && (meta.getPersistentDataContainer().has(PHONE_KEY, PersistentDataType.BYTE)
                || meta.getPersistentDataContainer().has(LEGACY_KEY, PersistentDataType.BYTE));
    }

    public static boolean hasPhone(Player player, PaperConfig config) {
        if (!config.requirePhoneItem()) {
            return true;
        }
        for (ItemStack item : player.getInventory().getContents()) {
            if (isPhone(item)) {
                return true;
            }
        }
        return false;
    }

    public static void registerRecipe() {
        Bukkit.removeRecipe(RECIPE_KEY);
        ShapedRecipe recipe = new ShapedRecipe(RECIPE_KEY, createPhone());
        recipe.shape("CGC", "CRC", "CIC");
        recipe.setIngredient('C', Material.COPPER_INGOT);
        recipe.setIngredient('G', Material.GLASS_PANE);
        recipe.setIngredient('R', Material.REDSTONE);
        recipe.setIngredient('I', Material.IRON_INGOT);
        Bukkit.addRecipe(recipe);
    }

    private PhoneItems() {
    }
}
