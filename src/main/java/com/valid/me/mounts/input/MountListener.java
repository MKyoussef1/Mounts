package com.valid.me.mounts.input;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.ability.MountAbility;
import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountState;
import com.valid.me.mounts.core.MountStats;
import com.valid.me.mounts.fx.MountFX;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.Optional;

/**
 * All mount input channels.
 *
 * ── SHIFT (VehicleExitEvent, always cancelled) ───────────────────────────────
 *
 *  Land / Swim mounts:
 *    Single  → IDLE ↔ ACTIVE toggle
 *    Double  → real dismount
 *
 *  Flying mounts — shift is the entire flight control gearbox:
 *    On ground + IDLE/ACTIVE → TAKING_OFF  (lift off)
 *    TAKING_OFF              → LANDING     (abort climb, come back down)
 *    ACTIVE (airborne)       → LANDING     (initiate descent)
 *    IDLE / hovering         → LANDING     (initiate descent)
 *    LANDING                 → TAKING_OFF  (abort descent, go back up)
 *    Double shift (any air state) → real dismount (drop)
 *
 * ── F KEY (PlayerSwapHandItemsEvent, always cancelled) ────────────────────────
 *    Mount with active ability → trigger / show cooldown
 *    Flying, no ability        → TAKING_OFF if on ground (same as single shift)
 *    Land / swim, no ability   → basic jump impulse
 *
 * ── FALL DAMAGE ───────────────────────────────────────────────────────────────
 *    cancelsFallDamage  → always cancelled
 *    dealsFallDamageOnLand → cancelled unless state was LANDING (normal landing is fine;
 *                            only applies when the player somehow drops from a flying mount
 *                            outside of the LANDING sequence)
 *
 * ── DISCONNECT ────────────────────────────────────────────────────────────────
 *    PlayerQuitEvent → force dismount
 */
public class MountListener implements Listener {

    private final Mounts       plugin;
    private final MountManager mountManager;

    public MountListener(Mounts plugin) {
        this.plugin       = plugin;
        this.mountManager = plugin.getMountManager();
    }

    // =========================================================================
    // SHIFT
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onVehicleExit(VehicleExitEvent event) {
        if (!(event.getExited() instanceof Player player)) return;
        if (mountManager.getActiveMount(player).isPresent()) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return; // trigger on key down only
        Player player = event.getPlayer();
        Optional<ActiveMount> opt = mountManager.getActiveMount(player);
        if (opt.isEmpty()) return;

        ActiveMount mount = opt.get();
        MountStats stats = mount.getDefinition().getStats();
        boolean realDismount = mount.handleShiftInput();
        if (realDismount) {
            mountManager.dismount(player);
            return;
        }

        if (stats.canFly()) handleFlyingShift(player, mount);
        else player.sendActionBar(Component.text(mount.isActive() ? "§aMount active" : "§7Idle — shift again to resume"));
    }

    /**
     * Flying mount shift state machine (single shift only — double is handled before this).
     * State after handleShiftInput() has already been set by the gear-box in ActiveMount.
     * We just need to trigger FX and send feedback.
     */
    private void handleFlyingShift(Player player, ActiveMount mount) {
        MountState newState = mount.getState();

        switch (newState) {
            case TAKING_OFF -> {
                MountFX.playTakeoffBurst(mount.getMountEntity().getLocation(), mount.getDefinition());
                player.sendActionBar(Component.text("§bTaking off…", NamedTextColor.AQUA));
            }
            case LANDING -> {
                player.sendActionBar(Component.text("§7Landing…", NamedTextColor.GRAY));
            }
            case IDLE -> {
                // Arrived at hover after ACTIVE→IDLE (land/idle on ground handled above)
                player.sendActionBar(Component.text("§7Hovering", NamedTextColor.GRAY));
            }
            case ACTIVE -> {
                player.sendActionBar(Component.text("§bFlying", NamedTextColor.AQUA));
            }
            default -> {}
        }
    }

    // =========================================================================
    // F KEY
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onSwapHandItems(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();

        Optional<ActiveMount> opt = mountManager.getActiveMount(player);
        if (opt.isEmpty()) return;

        event.setCancelled(true);

        ActiveMount mount = opt.get();
        MountStats  stats = mount.getDefinition().getStats();

        // --- Active ability ---
        if (mount.getDefinition().hasAbility()) {
            if (mount.isAbilityReady()) {
                mount.getDefinition().getAbility().ifPresent(ability -> {
                    ability.execute(mount);
                    mount.markAbilityUsed();
                    player.sendActionBar(Component.text("§6⚡ " + ability.getName(), NamedTextColor.GOLD));
                });
            } else {
                double pct    = mount.getAbilityCooldownProgress() * 100;
                String cdName = mount.getDefinition().getAbility()
                    .map(MountAbility::getName).orElse("Ability");
                player.sendActionBar(Component.text(
                    String.format("§c%s on cooldown (%.0f%%)", cdName, pct)));
            }
            return;
        }

        // --- Flying, no ability: F on ground = takeoff ---
        if (stats.canFly()) {
            if (mount.isGrounded() && (mount.isIdle() || mount.isActive())) {
                mount.setState(MountState.TAKING_OFF);
                MountFX.playTakeoffBurst(mount.getMountEntity().getLocation(), mount.getDefinition());
                player.sendActionBar(Component.text("§bTaking off!", NamedTextColor.AQUA));
            }
            // F while airborne: no-op — pitch controls vertical
            return;
        }

        // --- Land / swim: F = basic jump ---
        mount.getMountEntity().setVelocity(
            mount.getMountEntity().getVelocity().setY(0.55));
    }

    // =========================================================================
    // Disconnect
    // =========================================================================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        mountManager.dismount(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        // Avoid ghost mounts/orphans when players are teleported by other plugins.
        if (event.getTo() == null) return;
        if (event.getFrom().getWorld().equals(event.getTo().getWorld())
            && event.getFrom().distanceSquared(event.getTo()) < 256) return;
        mountManager.dismount(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        mountManager.dismount(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        mountManager.dismount(event.getPlayer());
    }

    // =========================================================================
    // Fall damage
    // =========================================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player player)) return;

        mountManager.getActiveMount(player).ifPresent(mount -> {
            MountStats stats = mount.getDefinition().getStats();

            // Always cancel if the mount grants fall immunity
            if (stats.cancelsFallDamage()) {
                event.setCancelled(true);
                return;
            }

            // dealsFallDamageOnLand: allow damage ONLY when the mount was mid-LANDING
            // (controlled approach). If the player fell off in any other way, cancel.
            if (stats.canFly()) {
                if (mount.isLanding()) {
                    // In a controlled landing — apply damage only if flag says so
                    if (!stats.dealsFallDamageOnLand()) event.setCancelled(true);
                } else {
                    // Uncontrolled drop from a flying mount — always cancel
                    event.setCancelled(true);
                }
            }
        });
    }
}
