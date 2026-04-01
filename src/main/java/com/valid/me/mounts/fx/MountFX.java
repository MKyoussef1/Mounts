package com.valid.me.mounts.fx;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountDefinition;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Centralised FX — sounds and particles for all mount lifecycle events.
 */
public class MountFX {

    private static final int AMBIENT_SOUND_INTERVAL_TICKS = 60;
    private static long tickCounter = 0;

    // ── Event sounds ────────────────────────────────────────────────────────

    public static void playMountSound(Player player, MountDefinition def) {
        player.getLocation().getWorld().playSound(
            player.getLocation(), def.getMountSound(), 1.0f, 1.0f);
    }

    public static void playDismountSound(Player player, MountDefinition def) {
        player.getLocation().getWorld().playSound(
            player.getLocation(), def.getDismountSound(), 1.0f, 1.0f);
    }

    /** Puff of smoke + mount particle on dismount. */
    public static void playDismountParticles(Location loc, MountDefinition def) {
        def.getMovementParticle().ifPresent(p ->
            loc.getWorld().spawnParticle((Particle) p,
                loc.clone().add(0, 0.5, 0), 20, 0.4, 0.3, 0.4, 0.05));
        loc.getWorld().spawnParticle(Particle.POOF,
            loc.clone().add(0, 0.5, 0), 12, 0.3, 0.2, 0.3, 0.04);
        loc.getWorld().playSound(loc, Sound.BLOCK_BEACON_DEACTIVATE, 0.5f, 1.6f);
    }

    /** Wing-beat burst when a flying mount lifts off. */
    public static void playTakeoffBurst(Location loc, MountDefinition def) {
        loc.getWorld().spawnParticle(Particle.CLOUD,
            loc.clone().add(0, 0.3, 0), 18, 0.5, 0.1, 0.5, 0.08);
        def.getMovementParticle().ifPresent(p ->
            loc.getWorld().spawnParticle((Particle) p,
                loc.clone().add(0, 0.5, 0), 10, 0.4, 0.2, 0.4, 0.05));
        loc.getWorld().playSound(loc, Sound.ENTITY_PHANTOM_FLAP, 0.8f, 0.9f);
    }

    /** Dust + thud when a flying mount touches down. */
    public static void playLandingBurst(Location loc, MountDefinition def) {
        loc.getWorld().spawnParticle(Particle.CLOUD,
            loc.clone().add(0, 0.3, 0), 14, 0.6, 0.1, 0.6, 0.06);
        def.getMovementParticle().ifPresent(p ->
            loc.getWorld().spawnParticle((Particle) p,
                loc.clone().add(0, 0.5, 0), 8, 0.4, 0.2, 0.4, 0.04));
        loc.getWorld().playSound(loc, Sound.ENTITY_HORSE_LAND, 1.0f, 0.85f);
    }

    // ── Per-tick ambient ────────────────────────────────────────────────────

    public static void tickAmbient(ActiveMount mount) {
        tickCounter++;
        Location loc = mount.getMountEntity().getLocation();

        if (mount.isActive()) {
            mount.getDefinition().getMovementParticle().ifPresent(p ->
                loc.getWorld().spawnParticle((Particle) p,
                    loc.clone().add(0, 0.2, 0), 3, 0.2, 0.1, 0.2, 0.0));
        }

        int offset = mount.getMountEntity().getEntityId() % AMBIENT_SOUND_INTERVAL_TICKS;
        if ((tickCounter + offset) % AMBIENT_SOUND_INTERVAL_TICKS == 0) {
            loc.getWorld().playSound(loc, mount.getDefinition().getAmbientSound(), 0.4f, 1.0f);
        }
    }
}
