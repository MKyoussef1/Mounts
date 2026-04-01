package com.valid.me.mounts.ability;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountState;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

/**
 * Adds a short, strong horizontal burst based on rider look direction.
 */
public class SprintAbility implements MountAbility {

    private final String name;
    private final double burst;

    public SprintAbility(String name, double burst) {
        this.name = name;
        this.burst = burst;
    }

    @Override
    public void execute(ActiveMount mount) {
        Entity entity = mount.getMountEntity();
        Vector direction = mount.getRider().getLocation().getDirection().setY(0).normalize();
        Vector velocity = entity.getVelocity().clone().multiply(0.7).add(direction.multiply(burst));
        Vector next = velocity.setY(Math.max(velocity.getY(), 0.18));
        entity.setVelocity(next);
        mount.setCurrentVelocity(next.clone().setY(0));
        mount.setState(MountState.ACTIVE);

        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_HORSE_GALLOP, 1.0f, 1.15f);
        entity.getWorld().spawnParticle(Particle.CLOUD, entity.getLocation().add(0, 0.2, 0), 12, 0.2, 0.1, 0.2, 0.02);
    }

    @Override
    public String getName() {
        return name;
    }
}
