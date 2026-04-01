package com.valid.me.mounts.ability;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountState;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

/**
 * A powerful directional hop — used by the Jaguar (low, fast arc)
 * and Frog (high, vertical-heavy arc).
 */
public class HopAbility implements MountAbility {

    private final String name;
    private final double horizontalBoost;
    private final double verticalBoost;

    /**
     * @param name            display name
     * @param horizontalBoost forward velocity added (blocks/tick)
     * @param verticalBoost   upward velocity added (blocks/tick)
     */
    public HopAbility(String name, double horizontalBoost, double verticalBoost) {
        this.name            = name;
        this.horizontalBoost = horizontalBoost;
        this.verticalBoost   = verticalBoost;
    }

    @Override
    public void execute(ActiveMount mount) {
        Entity entity = mount.getMountEntity();
        float yaw = mount.getRider().getLocation().getYaw();

        double radians = Math.toRadians(yaw);
        double dx = -Math.sin(radians) * horizontalBoost;
        double dz =  Math.cos(radians) * horizontalBoost;

        // Add to existing velocity so it feels organic
        Vector current = entity.getVelocity();
        Vector next = new Vector(
            current.getX() + dx,
            verticalBoost,
            current.getZ() + dz
        );
        entity.setVelocity(next);
        mount.setCurrentVelocity(next.clone().setY(0));
        mount.setState(MountState.ACTIVE);

        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_FROG_STEP, 1.0f, 0.8f);
    }

    @Override
    public String getName() { return name; }
}
