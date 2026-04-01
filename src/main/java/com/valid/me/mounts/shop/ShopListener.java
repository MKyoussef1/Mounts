package com.valid.me.mounts.shop;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Optional;

/**
 * Handles all click events inside the MountShopGUI inventory.
 */
public class ShopListener implements Listener {

    private final Mounts         plugin;
    private final MountRegistry  registry;
    private final MountManager   mountManager;
    private final PlayerMountData playerData;
    private final EconomyBridge  economy;

    public ShopListener(Mounts plugin) {
        this.plugin       = plugin;
        this.registry     = plugin.getMountRegistry();
        this.mountManager = plugin.getMountManager();
        this.playerData   = plugin.getPlayerMountData();
        this.economy      = plugin.getEconomyBridge();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getView().getTitle() == null) return;
        if (!event.getView().getTitle().startsWith(MountShopGUI.TITLE_PREFIX)) return;

        event.setCancelled(true); // never let items be moved

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        int slot = event.getRawSlot();

        // --- Navigation ---
        if (slot == 45) { // prev
            int page = currentPage(event.getView().getTitle());
            if (page > 0) openShop(player, page - 1);
            return;
        }
        if (slot == 53) { // next
            int page = currentPage(event.getView().getTitle());
            openShop(player, page + 1);
            return;
        }

        // --- Mount icon ---
        if (slot >= 45) return; // navigation row, not a mount icon

        String mountId = extractMountId(clicked);
        if (mountId == null) return;

        Optional<MountDefinition> defOpt = registry.get(mountId);
        if (defOpt.isEmpty()) return;
        MountDefinition def = defOpt.get();

        boolean isRightClick = event.isRightClick();

        if (isRightClick) {
            // Equip
            if (!MountShopGUI.isOwned(player, def, playerData)) {
                player.sendMessage("§cYou don't own this mount.");
                return;
            }
            if (mountManager.isRiding(player)) {
                player.sendMessage("§cDismount first before switching mounts.");
                return;
            }
            player.closeInventory();
            mountManager.summon(player, def);
        } else {
            // Purchase
            if (MountShopGUI.isOwned(player, def, playerData)) {
                player.sendMessage("§eYou already own this mount. Right-click to equip.");
                return;
            }
            if (!economy.canAfford(player, def.getShopEntry())) {
                player.sendMessage("§cYou cannot afford this mount. " + def.getShopEntry().displayLabel());
                return;
            }
            boolean charged = economy.charge(player, def.getShopEntry());
            if (!charged) {
                player.sendMessage("§cPurchase failed. Check your balance.");
                return;
            }
            playerData.addOwnedMount(player.getUniqueId(), def.getId());
            player.sendMessage("§aPurchased §f" + def.getDisplayName() + "§a! Right-click to equip.");
            // Refresh GUI so the icon turns green
            openShop(player, currentPage(event.getView().getTitle()));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getView().getTitle() == null) return;
        if (event.getView().getTitle().startsWith(MountShopGUI.TITLE_PREFIX)) {
            event.setCancelled(true);
        }
    }

    // -------------------------------------------------------------------------

    private void openShop(Player player, int page) {
        MountShopGUI.open(player, registry, mountManager, playerData, economy, page);
    }

    private int currentPage(String title) {
        // Title format: "...Page X/Y"
        try {
            String[] parts = title.split("Page ")[1].split("/");
            return Integer.parseInt(parts[0].trim()) - 1;
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractMountId(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) return null;
        List<String> lore = meta.getLore();
        for (String line : lore) {
            if (line.startsWith(MountShopGUI.ID_LORE_MARKER)) {
                return line.substring(MountShopGUI.ID_LORE_MARKER.length()).trim();
            }
        }
        return null;
    }
}
