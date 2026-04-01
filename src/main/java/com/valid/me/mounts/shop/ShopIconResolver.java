package com.valid.me.mounts.shop;

import com.valid.me.mounts.core.MountDefinition;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Optional;

/**
 * Resolves mount shop icons from either:
 *  - material:<MATERIAL_NAME>
 *  - itemsadder:<namespace:item>
 * If resolving fails, falls back to MountDefinition#getGuiItem().
 */
public final class ShopIconResolver {

    private ShopIconResolver() {}

    public static ItemStack resolveIcon(Player player, MountDefinition def) {
        Optional<String> raw = def.getGuiIconKey();
        if (raw.isEmpty()) return def.getGuiItem().clone();

        String key = raw.get().trim();
        if (key.isEmpty()) return def.getGuiItem().clone();

        if (startsWithIgnoreCase(key, "material:")) {
            return resolveMaterial(key.substring("material:".length()))
                .orElseGet(() -> def.getGuiItem().clone());
        }

        if (startsWithIgnoreCase(key, "itemsadder:")) {
            return resolveItemsAdder(player, key.substring("itemsadder:".length()))
                .orElseGet(() -> def.getGuiItem().clone());
        }

        // Backward-compatible shorthand: try as material first, then ItemsAdder id.
        return resolveMaterial(key)
            .or(() -> resolveItemsAdder(player, key))
            .orElseGet(() -> def.getGuiItem().clone());
    }

    private static Optional<ItemStack> resolveMaterial(String materialName) {
        try {
            Material material = Material.valueOf(materialName.trim().toUpperCase(Locale.ROOT));
            return Optional.of(new ItemStack(material));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static Optional<ItemStack> resolveItemsAdder(Player player, String namespacedId) {
        if (player == null || player.getServer().getPluginManager().getPlugin("ItemsAdder") == null) {
            return Optional.empty();
        }

        try {
            Class<?> customStackClass = Class.forName("dev.lone.itemsadder.api.CustomStack");
            Method byName = customStackClass.getMethod("getInstance", String.class);
            Object customStack = byName.invoke(null, namespacedId.trim());
            if (customStack == null) return Optional.empty();

            Method itemStackMethod = customStackClass.getMethod("getItemStack");
            Object stackObj = itemStackMethod.invoke(customStack);
            if (stackObj instanceof ItemStack stack) {
                return Optional.of(stack.clone());
            }
        } catch (Throwable ignored) {
            // Intentionally swallowed: ItemsAdder may be absent / incompatible.
        }

        return Optional.empty();
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
