package com.valid.me.mounts.ability;

import com.valid.me.mounts.core.ActiveMount;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

/**
 * Plunges the mount straight down at speed — designed for the Frog
 * so it can rapidly submerge when swimming.
 */
public class DiveAbility implements MountAbility {

    private final double diveForce;

    public DiveAbility(double diveForce) {
        this.diveForce = diveForce;
    }

    @Override
    public void execute(ActiveMount mount) {
        Entity entity = mount.getMountEntity();
        Vector v = entity.getVelocity();
        entity.setVelocity(new Vector(v.getX(), -diveForce, v.getZ()));
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_GENERIC_SPLASH, 1.2f, 1.0f);
    }

    @Override
    public String getName() { return "Dive"; }
}
