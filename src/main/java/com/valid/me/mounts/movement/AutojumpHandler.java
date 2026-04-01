package com.valid.me.mounts.movement;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountStats;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Detects obstacles in front of the mount and applies an upward velocity
 * impulse to hop over small block height differences.
 *
 * Strategy:
 *   1. Cast a ray from the entity's foot level forward in the rider's yaw.
 *   2. Check blocks at ground level and at 1 block up within the lookahead distance.
 *   3. If a climbable obstacle is found (height delta ≤ autojumpHeight), jump.
 */
public class AutojumpHandler {

    private static final double LOOKAHEAD_BLOCKS = 1.2;
    private static final double JUMP_IMPULSE      = 0.50; // base jump, scaled by height

    /**
     * Should be called every movement tick for land mounts that are ACTIVE.
     */
    public static void attemptAutojump(ActiveMount mount) {
        MountStats stats = mount.getDefinition().getStats();
        if (stats.getAutojumpHeight() <= 0) return;
        if (!mount.isActive()) return;

        Entity entity = mount.getMountEntity();
        Player rider  = mount.getRider();

        // Only jump if entity is (nearly) on the ground
        if (!isOnGround(entity)) return;

        float yaw     = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);
        double lookX   = -Math.sin(radians);
        double lookZ   =  Math.cos(radians);

        Location foot = entity.getLocation();
        double checkX = foot.getX() + lookX * LOOKAHEAD_BLOCKS;
        double checkZ = foot.getZ() + lookZ * LOOKAHEAD_BLOCKS;

        // Obstacle block at foot level
        Block obstacleBlock = foot.getWorld().getBlockAt(
            (int) Math.floor(checkX),
            (int) Math.floor(foot.getY()),
            (int) Math.floor(checkZ)
        );

        if (obstacleBlock.isPassable()) return; // nothing in the way

        // Measure how high the obstacle is above the mount's current Y
        double obstacleTopY = obstacleBlock.getY() + 1.0;
        double heightDelta  = obstacleTopY - foot.getY();

        if (heightDelta <= 0 || heightDelta > stats.getAutojumpHeight()) return;

        // Jump! Scale impulse with height required
        double impulse = JUMP_IMPULSE * (0.5 + (heightDelta / stats.getAutojumpHeight()) * 0.5);
        Vector v = entity.getVelocity();
        entity.setVelocity(new Vector(v.getX(), impulse, v.getZ()));
    }

    private static boolean isOnGround(Entity entity) {
        // Check if velocity Y is near zero and block below is solid
        if (Math.abs(entity.getVelocity().getY()) > 0.1) return false;
        Location below = entity.getLocation().subtract(0, 0.1, 0);
        return !below.getBlock().isPassable();
    }
}
