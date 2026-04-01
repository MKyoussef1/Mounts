package com.valid.me.mounts.command;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountRegistry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * /mount <type>   - summon a mount beneath the player
 * /dismount       - force-dismount the player (real dismount, bypasses shift)
 * /mounts list    - list all registered mount types
 */
public class MountCommand implements CommandExecutor, TabCompleter {

    private final Mounts plugin;
    private final MountManager mountManager;
    private final MountRegistry mountRegistry;

    public MountCommand(Mounts plugin) {
        this.plugin        = plugin;
        this.mountManager  = plugin.getMountManager();
        this.mountRegistry = plugin.getMountRegistry();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use mount commands.");
            return true;
        }

        String cmd = command.getName().toLowerCase();

        // /dismount
        if (cmd.equals("dismount")) {
            if (!mountManager.isRiding(player)) {
                player.sendMessage("§cYou are not riding a mount.");
                return true;
            }
            mountManager.dismount(player);
            player.sendMessage("§7You dismounted.");
            return true;
        }

        // /mount
        if (args.length == 0) {
            player.sendMessage("§eUsage: /mount <type> | /mount list");
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            player.sendMessage("§6Available mounts:");
            mountRegistry.all().forEach(def ->
                player.sendMessage("  §f" + def.getId() + " §7- " + def.getDisplayName())
            );
            return true;
        }

        if (mountManager.isRiding(player)) {
            player.sendMessage("§cYou are already riding a mount. Dismount first.");
            return true;
        }

        String mountId = args[0].toLowerCase();
        Optional<MountDefinition> defOpt = mountRegistry.get(mountId);
        if (defOpt.isEmpty()) {
            player.sendMessage("§cUnknown mount type: §f" + mountId);
            player.sendMessage("§7Use §f/mount list §7to see available mounts.");
            return true;
        }

        if (!player.hasPermission("mounts.ride." + mountId) && !player.hasPermission("mounts.ride.*")) {
            player.sendMessage("§cYou don't have permission to ride the §f" + defOpt.get().getDisplayName() + "§c.");
            return true;
        }

        mountManager.summon(player, defOpt.get());
        player.sendMessage("§aYou mounted the §f" + defOpt.get().getDisplayName() + "§a!");
        player.sendMessage("§7§oShift once to pause · Shift twice to dismount"
            + (defOpt.get().hasAbility() ? " · F to use ability" : " · F to jump"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (command.getName().equalsIgnoreCase("mount") && args.length == 1) {
            completions.add("list");
            mountRegistry.all().stream()
                .map(MountDefinition::getId)
                .filter(id -> id.startsWith(args[0].toLowerCase()))
                .forEach(completions::add);
        }
        return completions;
    }
}
