package com.valid.me.mounts.movement;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.fx.MountFX;
import com.valid.me.mounts.input.SteeringController;
import net.kyori.adventure.text.Component;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Core game loop — ticks every server tick for all active mounts.
 *
 * Per-mount order:
 *  1. Guard: rider online + still seated
 *  2. Steering + state transitions (TAKING_OFF / LANDING / ACTIVE / IDLE)
 *  3. Autojump (land-only)
 *  4. HUD: action bar for ability cooldown bar (every 4 ticks)
 *         and stamina bar for flying mounts (every 4 ticks)
 *  5. Ambient FX
 */
public class MovementTask extends BukkitRunnable {

    private final Mounts       plugin;
    private final MountManager mountManager;
    private long tick = 0;

    public MovementTask(Mounts plugin) {
        this.plugin       = plugin;
        this.mountManager = plugin.getMountManager();
    }

    @Override
    public void run() {
        tick++;

        for (ActiveMount mount : mountManager.allActiveMounts()) {
            mount.tickPassengerGrace();

            if (!mount.getRider().isOnline()) {
                mountManager.dismount(mount.getRider());
                continue;
            }
            if (!mount.hasPassengerGrace() && !mount.getMountEntity().getPassengers().contains(mount.getRider())) {
                mountManager.dismount(mount.getRider());
                continue;
            }

            // 1. Steering
            SteeringController.tick(mount);

            // 2. Autojump — land mounts only, not while in water or air
            boolean inWater = mount.getMountEntity().isInWater();
            boolean canFly  = mount.getDefinition().getStats().canFly();
            if (!inWater && !canFly && mount.isActive()) {
                AutojumpHandler.attemptAutojump(mount);
            }

            // 3. HUD (every 4 ticks)
            if (tick % 4 == 0) {
                tickHUD(mount);
            }

            // 4. Ambient FX
            MountFX.tickAmbient(mount);
        }
    }

    private void tickHUD(ActiveMount mount) {
        var stats  = mount.getDefinition().getStats();
        var player = mount.getRider();

        // Stamina bar takes priority for flying mounts
        if (stats.canFly() && stats.getFlightStaminaSeconds() > 0) {
            double frac   = mount.getStaminaFraction();
            int    filled = (int) (frac * 10);
            String color  = frac > 0.5 ? "§a" : frac > 0.25 ? "§e" : "§c";
            String bar    = color + "█".repeat(filled) + "§8" + "█".repeat(10 - filled);
            String state  = switch (mount.getState()) {
                case TAKING_OFF -> " §bTaking off";
                case LANDING    -> " §7Landing";
                case IDLE       -> " §7Hovering";
                default         -> "";
            };
            player.sendActionBar(Component.text("§7Stamina: " + bar + state));
            return;
        }

        // Ability cooldown bar
        if (mount.getDefinition().hasAbility()) {
            double pct = mount.getAbilityCooldownProgress();
            if (pct < 1.0) {
                int filled = (int) (pct * 10);
                String bar = "§6" + "█".repeat(filled) + "§8" + "█".repeat(10 - filled);
                player.sendActionBar(Component.text(bar));
            }
        }
    }
}
