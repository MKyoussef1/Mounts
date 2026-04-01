package com.valid.me.mounts;

import com.github.retrooper.packetevents.PacketEvents;
import com.valid.me.mounts.api.MountsAPI;
import com.valid.me.mounts.command.MountCommand;
import com.valid.me.mounts.command.ShopCommand;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountRegistry;
import com.valid.me.mounts.input.MountListener;
import com.valid.me.mounts.movement.MovementTask;
import com.valid.me.mounts.shop.EconomyBridge;
import com.valid.me.mounts.shop.PlayerMountData;
import com.valid.me.mounts.shop.ShopListener;
import com.valid.me.mounts.util.MountDefinitions;
import com.valid.me.mounts.util.MountTag;
import com.valid.me.mounts.util.OrphanCleaner;
import org.bukkit.plugin.java.JavaPlugin;

public final class Mounts extends JavaPlugin {

    private MountRegistry   mountRegistry;
    private MountManager    mountManager;
    private MovementTask    movementTask;
    private PlayerMountData playerMountData;
    private EconomyBridge   economyBridge;

    // REMOVED onLoad() - You do not need this when using the standalone plugin!

    @Override
    public void onEnable() {
        // REMOVED PacketEvents.getAPI().init() - The standalone plugin does this automatically.

        // NBT tag key — must be ready before orphan sweep or any summon
        MountTag.init(this);

        // Orphan sweep: remove entities surviving from a crash
        OrphanCleaner.sweep(this);

        // Core systems
        mountRegistry   = new MountRegistry();
        mountManager    = new MountManager(this);

        // Economy + shop data
        economyBridge   = new EconomyBridge(this);
        playerMountData = new PlayerMountData(this);
        playerMountData.load();

        // Register built-in mount species
        MountDefinitions.registerAll(mountRegistry);
        getLogger().info("Registered " + mountRegistry.all().size() + " mount type(s).");

        // Public API
        MountsAPI.init(this);

        // Listeners
        getServer().getPluginManager().registerEvents(new MountListener(this), this);
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);

        // Commands
        MountCommand mountCmd = new MountCommand(this);
        getCommand("mount").setExecutor(mountCmd);
        getCommand("mount").setTabCompleter(mountCmd);
        getCommand("dismount").setExecutor(mountCmd);

        ShopCommand shopCmd = new ShopCommand(this);
        getCommand("mountshop").setExecutor(shopCmd);

        // Movement tick
        movementTask = new MovementTask(this);
        movementTask.runTaskTimer(this, 1L, 1L);

        getLogger().info("Mounts engine enabled.");
    }

    @Override
    public void onDisable() {
        if (movementTask    != null) movementTask.cancel();
        if (mountManager    != null) mountManager.dismountAll();
        if (playerMountData != null) playerMountData.save();

        // REMOVED PacketEvents.getAPI().terminate()
        getLogger().info("Mounts engine disabled — all mounts removed.");
    }

    public MountRegistry   getMountRegistry()   { return mountRegistry; }
    public MountManager    getMountManager()    { return mountManager; }
    public PlayerMountData getPlayerMountData() { return playerMountData; }
    public EconomyBridge   getEconomyBridge()   { return economyBridge; }
}