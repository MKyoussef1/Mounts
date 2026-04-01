package com.valid.me.mounts.shop;

import me.clip.placeholderapi.PlaceholderAPI;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * Soft-dependency bridge for Vault and PlaceholderAPI (CoinsEngine fallback).
 *
 * Both are optional — if a plugin is absent, any attempt to charge via that
 * provider returns false (purchase fails) with a log warning.
 *
 * CoinsEngine balances are now read via PlaceholderAPI, and charges are processed
 * by dispatching console commands, dropping the direct CoinsEngine API dependency.
 */
public class EconomyBridge {

    private Economy vaultEconomy = null;
    private boolean papiLoaded   = false;
    private final Logger log;

    public EconomyBridge(JavaPlugin plugin) {
        this.log = plugin.getLogger();

        // --- Vault ---
        if (plugin.getServer().getPluginManager().isPluginEnabled("Vault")) {
            RegisteredServiceProvider<Economy> rsp =
                    plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) {
                vaultEconomy = rsp.getProvider();
                log.info("[EconomyBridge] Vault economy hooked.");
            } else {
                log.warning("[EconomyBridge] Vault found but no economy provider registered.");
            }
        }

        // --- PlaceholderAPI ---
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            papiLoaded = true;
            log.info("[EconomyBridge] PlaceholderAPI hooked for CoinsEngine features.");
        }
    }

    // =========================================================================
    // Vault
    // =========================================================================

    public boolean hasVault()                          { return vaultEconomy != null; }
    public double getVaultBalance(Player p)            { return hasVault() ? vaultEconomy.getBalance(p) : 0; }
    public boolean hasVaultFunds(Player p, double amt) { return hasVault() && getVaultBalance(p) >= amt; }

    /**
     * Deducts `amount` from the player's Vault balance.
     * @return true on success
     */
    public boolean chargeVault(Player p, double amount) {
        if (!hasVault()) {
            log.warning("[EconomyBridge] Vault charge attempted but Vault not loaded.");
            return false;
        }
        if (!hasVaultFunds(p, amount)) return false;
        vaultEconomy.withdrawPlayer(p, amount);
        return true;
    }

    // =========================================================================
    // CoinsEngine (Via PlaceholderAPI & Commands)
    // =========================================================================

    public boolean hasPAPI() { return papiLoaded; }

    public double getCoinsEngineBalance(Player p, String coinType) {
        if (!hasPAPI()) return 0;

        // Default to "gems" if config doesn't specify a currency
        if (coinType == null || coinType.isBlank()) {
            coinType = "gems";
        }

        try {
            // Using the raw balance placeholder for accurate mathematical comparison
            String placeholder = "%coinsengine_balance_raw_" + coinType + "%";
            String parsedStr = PlaceholderAPI.setPlaceholders(p, placeholder);

            // If PAPI fails to parse, it returns the unparsed placeholder string
            if (parsedStr.equals(placeholder)) {
                log.warning("[EconomyBridge] Unparsed placeholder: " + placeholder + ". Is the CoinsEngine PAPI expansion active?");
                return 0;
            }

            return Double.parseDouble(parsedStr);
        } catch (NumberFormatException e) {
            log.warning("[EconomyBridge] Error parsing CoinsEngine balance (Is it a valid number?): " + e.getMessage());
            return 0;
        } catch (Exception e) {
            log.warning("[EconomyBridge] Unexpected error fetching CoinsEngine balance: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Deducts `amount` of `coinType` from the player's CoinsEngine wallet via console command.
     * @return true on success
     */
    public boolean chargeCoinsEngine(Player p, double amount, String coinType) {
        // Default to "gems" if config doesn't specify a currency
        if (coinType == null || coinType.isBlank()) {
            coinType = "gems";
        }

        if (!hasPAPI()) {
            log.warning("[EconomyBridge] CoinsEngine charge attempted but PlaceholderAPI not loaded.");
            return false;
        }

        double balance = getCoinsEngineBalance(p, coinType);
        if (balance < amount) return false;

        try {
            // Dispatch CoinsEngine take command via Console
            // Format: /coinsengine take <player> <currency> <amount>
            // Using String.valueOf(amount) to avoid locale decimal formatting issues (e.g., commas instead of dots)
            String command = "coinsengine take " + p.getName() + " " + coinType + " " + String.valueOf(amount);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            return true;
        } catch (Exception e) {
            log.warning("[EconomyBridge] CoinsEngine withdraw command execution failed: " + e.getMessage());
            return false;
        }
    }

    // =========================================================================
    // Unified charge
    // =========================================================================

    /**
     * Charges the player according to the ShopEntry's price type.
     * @return true if charge succeeded (or no charge was needed)
     */
    public boolean charge(Player player, ShopEntry entry) {
        return switch (entry.getType()) {
            case VAULT        -> chargeVault(player, entry.getAmount());
            case COINS_ENGINE -> chargeCoinsEngine(player, entry.getAmount(), entry.getCoinType());
            case PERMISSION   -> player.hasPermission(entry.getPermissionNode());
            case FREE         -> true;
        };
    }

    /**
     * Returns true if the player can afford this entry (without actually charging).
     */
    public boolean canAfford(Player player, ShopEntry entry) {
        return switch (entry.getType()) {
            case VAULT        -> hasVaultFunds(player, entry.getAmount());
            case COINS_ENGINE -> getCoinsEngineBalance(player, entry.getCoinType()) >= entry.getAmount();
            case PERMISSION   -> player.hasPermission(entry.getPermissionNode());
            case FREE         -> true;
        };
    }
}