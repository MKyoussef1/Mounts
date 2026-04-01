package com.valid.me.mounts.fx;

import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.fx.ScaleUtil;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Plays a summon animation when a mount is spawned:
 *
 *   Phase 1 (ticks 0-15):  Rising spiral of mount-type particles + scale grows 0 → final
 *   Phase 2 (tick 16):     Burst of END_ROD particles, mount sound, full size locked in
 *
 * The entity starts at scale 0 (invisible) and scales up so the mount
 * "materialises" rather than popping in.
 */
public class SummonAnimation extends BukkitRunnable {

    private static final int DURATION_TICKS = 16;

    private final Entity entity;
    private final MountDefinition def;
    private final JavaPlugin plugin;

    private int tick = 0;
    private final double finalScale;

    public SummonAnimation(Entity entity, MountDefinition def, JavaPlugin plugin) {
        this.entity     = entity;
        this.def        = def;
        this.plugin     = plugin;
        this.finalScale = def.getStats().getScale();
    }

    /** Factory — starts the animation immediately. */
    public static void play(Entity entity, MountDefinition def, JavaPlugin plugin) {
        // Start at scale 0 so entity is invisible until it grows
        ScaleUtil.setScale(entity, 0.01);
        new SummonAnimation(entity, def, plugin).runTaskTimer(plugin, 0L, 1L);
    }

    @Override
    public void run() {
        if (entity.isDead() || !entity.isValid()) {
            cancel();
            return;
        }

        tick++;
        Location center = entity.getLocation().clone().add(0, 0.5, 0);
        double progress = (double) tick / DURATION_TICKS; // 0 → 1

        if (tick <= DURATION_TICKS) {
            // --- Spiral particles ---
            double angle  = tick * (Math.PI * 2.0 / 5.0); // 72° per tick
            double radius = 0.8 * (1.0 - progress);       // spiral tightens as mount appears
            double spiralX = Math.cos(angle) * radius;
            double spiralZ = Math.sin(angle) * radius;
            double spiralY = progress * 1.5;

            Location particleLoc = center.clone().add(spiralX, spiralY, spiralZ);

            // Primary: mount-specific particle
            def.getMovementParticle().ifPresent(p ->
                center.getWorld().spawnParticle((Particle) p, particleLoc, 2, 0.05, 0.05, 0.05, 0)
            );

            // Secondary: always emit ENCHANT for magical feel
            center.getWorld().spawnParticle(Particle.ENCHANT, particleLoc, 4, 0.15, 0.15, 0.15, 0.3);

            // Scale grows eased: ease-out cubic
            double easedScale = finalScale * easeOutCubic(progress);
            ScaleUtil.setScale(entity, Math.max(0.01, easedScale));

            // Rising whoosh sound at mid-point
            if (tick == DURATION_TICKS / 2) {
                center.getWorld().playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.8f);
            }

        } else {
            // --- Burst phase ---
            ScaleUtil.setScale(entity, finalScale); // lock in final scale

            // Starburst of END_ROD particles
            for (int i = 0; i < 16; i++) {
                double a = Math.toRadians(i * 22.5);
                double bx = Math.cos(a) * 0.8;
                double bz = Math.sin(a) * 0.8;
                center.getWorld().spawnParticle(Particle.END_ROD,
                    center.clone().add(bx, 0.3, bz), 1, 0, 0, 0, 0.12);
            }

            // Final summon sound
            center.getWorld().playSound(center, def.getMountSound(), 1.0f, 1.0f);
            center.getWorld().playSound(center, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.4f, 2.0f);

            cancel();
        }
    }

    /** Ease-out cubic: fast start, slow end. */
    private static double easeOutCubic(double t) {
        return 1.0 - Math.pow(1.0 - t, 3.0);
    }
}
