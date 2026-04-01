package com.valid.me.mounts.command;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.shop.MountShopGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Opens the mount shop GUI. */
public class ShopCommand implements CommandExecutor {

    private final Mounts plugin;

    public ShopCommand(Mounts plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can open the mount shop.");
            return true;
        }
        if (!player.hasPermission("mounts.shop")) {
            player.sendMessage("§cYou don't have permission to open the mount shop.");
            return true;
        }
        MountShopGUI.open(player,
            plugin.getMountRegistry(),
            plugin.getMountManager(),
            plugin.getPlayerMountData(),
            plugin.getEconomyBridge(),
            0);
        return true;
    }
}
