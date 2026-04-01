package com.valid.me.mounts.shop;

import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountRegistry;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A paginated 54-slot chest GUI.
 *
 * Slots 0-44: mount entries (5 rows × 9 cols = 45)
 * Slot 45: prev page       Slot 46-52: decorative glass
 * Slot 53: next page
 *
 * Each mount icon shows:
 *   - Green name if owned / unlocked
 *   - Red name if not owned
 *   - Lore: stats summary + price
 *   - Left-click:  buy (if affordable + not owned)
 *   - Right-click: equip (if owned)
 *
 * Slot colour coding:
 *   LIME_STAINED_GLASS_PANE  = owned
 *   RED_STAINED_GLASS_PANE   = not affordable
 *   YELLOW_STAINED_GLASS_PANE = affordable but not yet bought
 */
public class MountShopGUI {

    public static final String TITLE_PREFIX = "§8[§6Mounts§8] §f";
    private static final int PAGE_SIZE = 45;

    // Slot in the item's NBT lore we embed the mount id (for click handler)
    public static final String ID_LORE_MARKER = "§0ID:";

    private MountShopGUI() {}

    /** Opens the shop inventory for the given player at the given page (0-indexed). */
    public static void open(Player player, MountRegistry registry,
                            MountManager mountManager, PlayerMountData data,
                            EconomyBridge economy, int page) {

        List<MountDefinition> all = new ArrayList<>(registry.all());
        int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) PAGE_SIZE));
        int safePage   = Math.max(0, Math.min(page, totalPages - 1));

        Inventory inv = Bukkit.createInventory(null, 54,
            TITLE_PREFIX + "Page " + (safePage + 1) + "/" + totalPages);

        // --- Mount icons ---
        int start = safePage * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, all.size());
        for (int i = start; i < end; i++) {
            MountDefinition def = all.get(i);
            inv.setItem(i - start, buildMountIcon(player, def, data, economy));
        }

        // --- Navigation row (row 6) ---
        fillNavRow(inv, safePage, totalPages);

        player.openInventory(inv);
    }

    // -------------------------------------------------------------------------

    private static ItemStack buildMountIcon(Player player, MountDefinition def,
                                            PlayerMountData data, EconomyBridge economy) {
        boolean owned     = isOwned(player, def, data);
        boolean canAfford = economy.canAfford(player, def.getShopEntry());

        ItemStack icon = ShopIconResolver.resolveIcon(player, def);
        ItemMeta meta  = icon.getItemMeta();

        // --- Name ---
        String nameColor = owned ? "§a" : (canAfford ? "§e" : "§c");
        meta.setDisplayName(nameColor + def.getDisplayName());

        // --- Lore ---
        List<String> lore = new ArrayList<>();
        lore.add("§8" + def.getEntityType().name().replace("_", " "));
        lore.add("");

        // Stats summary
        var stats = def.getStats();
        lore.add("§7Speed: §f" + fmt(stats.getMaxSpeed() * 20, 1) + " b/s");
        if (stats.canFly()) {
            lore.add("§7Flight: §f" + fmt(stats.getFlightSpeed() * 20, 1) + " b/s");
            if (stats.getFlightStaminaSeconds() > 0)
                lore.add("§7Stamina: §f" + fmt(stats.getFlightStaminaSeconds(), 0) + "s");
            else
                lore.add("§7Stamina: §aInfinite");
        }
        if (stats.getSwimSpeed() > 0.1)
            lore.add("§7Swim: §f" + fmt(stats.getSwimSpeed() * 20, 1) + " b/s");
        if (stats.cancelsFallDamage()) lore.add("§aNo fall damage");
        if (stats.dealsFallDamageOnLand()) lore.add("§cLanding deals fall damage");
        if (def.hasAbility())
            lore.add("§6⚡ Ability: §f" + def.getAbility().map(a -> a.getName()).orElse("?"));

        lore.add("");

        // Price / status
        if (owned) {
            lore.add("§aOwned");
            lore.add("§7Right-click to equip");
        } else {
            lore.add("§7Price: " + def.getShopEntry().displayLabel());
            if (canAfford) lore.add("§eLeft-click to purchase");
            else           lore.add("§cCannot afford");
        }
        lore.add("§8F = ability / jump");
        lore.add("§8Shift = mode / land / dismount");

        // Hidden id marker — used by ShopListener to identify what was clicked
        lore.add(ID_LORE_MARKER + def.getId());

        meta.setLore(lore);
        icon.setItemMeta(meta);

        // Pane overlay via slot indicator — handled visually by border material (see below)
        return icon;
    }

    private static void fillNavRow(Inventory inv, int page, int totalPages) {
        ItemStack filler = glass(Material.BLACK_STAINED_GLASS_PANE, " ");

        for (int i = 45; i < 54; i++) inv.setItem(i, filler);

        if (page > 0) {
            ItemStack prev = glass(Material.ARROW, "§aPrevious page");
            inv.setItem(45, prev);
        }
        if (page < totalPages - 1) {
            ItemStack next = glass(Material.ARROW, "§aNext page");
            inv.setItem(53, next);
        }

        // Centre decoration
        ItemStack centre = glass(Material.LIME_STAINED_GLASS_PANE, "§6Mount Shop");
        inv.setItem(49, centre);
    }

    private static ItemStack glass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    // -------------------------------------------------------------------------

    /**
     * Returns true if the player has access to this mount without purchasing it.
     * A mount is "owned" if:
     *   - The ShopEntry is PERMISSION type and they have the node, OR
     *   - The ShopEntry is FREE, OR
     *   - They have the wildcard mounts.ride.*, OR
     *   - PlayerMountData records them as having bought it.
     */
    public static boolean isOwned(Player player, MountDefinition def, PlayerMountData data) {
        ShopEntry entry = def.getShopEntry();
        if (entry.getType() == PriceType.FREE)       return true;
        if (player.hasPermission("mounts.ride.*"))   return true;
        if (entry.getType() == PriceType.PERMISSION && player.hasPermission(entry.getPermissionNode())) return true;
        return data.ownsMount(player.getUniqueId(), def.getId());
    }

    private static String fmt(double v, int decimals) {
        return String.format("%." + decimals + "f", v);
    }
}
