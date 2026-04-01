package com.valid.me.mounts.input;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountState;
import com.valid.me.mounts.core.MountStats;
import com.valid.me.mounts.fx.MountFX;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Converts rider look direction + mount state into entity velocity every tick.
 *
 * State machine for flying mounts:
 *   TAKING_OFF → climbs at takeoffClimbSpeed, transitions to IDLE when AGL >= takeoffClearHeight
 *   ACTIVE     → full pitch/yaw flight; stamina drains; forced to IDLE when stamina hits 0
 *   IDLE       → hover: inertia bled off by hoverDriftFactor, gravity disabled, stamina recharges
 *   LANDING    → controlled descent at landingDescentSpeed; when touchdown detected → IDLE on ground
 *
 * Land / Swim states are unchanged from before.
 */
public class SteeringController {

    public static void tick(ActiveMount mount) {
        MountStats stats  = mount.getDefinition().getStats();
        Entity     entity = mount.getMountEntity();
        Player     rider  = mount.getRider();

        switch (mount.getState()) {
            case TAKING_OFF  -> tickTakeoff(mount, stats, entity, rider);
            case LANDING     -> tickLanding(mount, stats, entity, rider);
            case ACTIVE      -> {
                if (stats.canFly())              tickFlight(mount, stats, rider, entity);
                else if (entity.isInWater())     tickSwim(mount, stats, rider, entity);
                else                             tickLand(mount, stats, rider, entity);
            }
            case IDLE        -> {
                if (stats.canFly())              tickHover(mount, stats, entity);
                else                             applyDeceleration(mount, stats, entity);
            }
            case DISMOUNTING -> {} // handled in MountListener before this runs
        }
    }

    // =========================================================================
    // TAKING_OFF — climb until clear of ground
    // =========================================================================

    private static void tickTakeoff(ActiveMount mount, MountStats stats, Entity entity, Player rider) {
        entity.setGravity(false);
        faceRider(entity, rider, rider.getLocation().getPitch());

        float  yaw     = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);
        double hSpd    = stats.getFlightSpeed() * 0.25;

        double vx = -Math.sin(radians) * hSpd;
        double vz =  Math.cos(radians) * hSpd;
        entity.setVelocity(new Vector(vx, stats.getTakeoffClimbSpeed(), vz));

        double groundY   = findGroundY(entity);
        double heightAGL = entity.getLocation().getY() - groundY;

        if (heightAGL >= stats.getTakeoffClearHeight()) {
            mount.setState(MountState.IDLE);
            mount.setCurrentVelocity(new Vector(vx, 0, vz));
        }

        // Recharge stamina is NOT active during takeoff — climbing costs energy
    }

    // =========================================================================
    // LANDING — controlled descent until touchdown
    // =========================================================================

    private static void tickLanding(ActiveMount mount, MountStats stats, Entity entity, Player rider) {
        entity.setGravity(false);
        faceRider(entity, rider, rider.getLocation().getPitch());

        float  yaw     = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);
        // Allow some horizontal steering during approach
        double hSpd    = stats.getFlightSpeed() * 0.35;

        double vx = -Math.sin(radians) * hSpd;
        double vz =  Math.cos(radians) * hSpd;
        entity.setVelocity(new Vector(vx, -stats.getLandingDescentSpeed(), vz));

        // Stamina recharges while landing (gliding in costs less than active flight)
        mount.rechargeStamina(stats.getStaminaRechargeRate() * 0.5);

        if (mount.checkLandingTouchdown()) {
            // Fully on the ground
            entity.setGravity(true);
            entity.setVelocity(new Vector(0, 0, 0));
            mount.setCurrentVelocity(new Vector(0, 0, 0));
            mount.setState(MountState.IDLE);
            MountFX.playLandingBurst(entity.getLocation(), mount.getDefinition());
        }
    }

    // =========================================================================
    // ACTIVE FLIGHT — full pitch/yaw control, consumes stamina
    // =========================================================================

    private static void tickFlight(ActiveMount mount, MountStats stats, Player rider, Entity entity) {
        entity.setGravity(false);
        faceRider(entity, rider, rider.getLocation().getPitch());

        float  yaw     = rider.getLocation().getYaw();
        float  pitch   = rider.getLocation().getPitch();
        double radians = Math.toRadians(yaw);

        double targetX = -Math.sin(radians) * stats.getFlightSpeed();
        double targetZ =  Math.cos(radians) * stats.getFlightSpeed();

        double targetY;
        if (pitch < -10) {
            targetY = -pitch * stats.getAscentRate();
        } else if (pitch > 10) {
            targetY = -pitch * stats.getDescentRate();
        } else {
            targetY = 0;
        }
        double maxRise = stats.getAscentRate()  * 60;
        double maxSink = stats.getDescentRate() * 60;
        targetY = Math.max(-maxSink, Math.min(maxRise, targetY));

        // turnRadius controls air steering responsiveness (replaces steeringFactor for air)
        Vector current = mount.getCurrentVelocity();
        double tr      = stats.getTurnRadius();
        double newX    = approach(current.getX(), targetX, stats.getAcceleration(), stats.getDeceleration());
        double newZ    = approach(current.getZ(), targetZ, stats.getAcceleration(), stats.getDeceleration());
        // Blend using turnRadius (like steeringFactor but for air)
        newX = current.getX() + (newX - current.getX()) * tr;
        newZ = current.getZ() + (newZ - current.getZ()) * tr;

        double newY = approach(entity.getVelocity().getY(), targetY,
            stats.getAcceleration() * 0.5, stats.getDeceleration() * 0.5);

        mount.setCurrentVelocity(new Vector(newX, 0, newZ));
        entity.setVelocity(new Vector(newX, newY, newZ));

        // Drain stamina; force hover if exhausted
        if (mount.drainStamina()) {
            mount.setState(MountState.IDLE);
            mount.getRider().sendMessage("§cYour mount is exhausted — hovering to recover.");
        }
    }

    // =========================================================================
    // HOVER (IDLE in air) — bleed inertia, hold altitude, recharge stamina
    // =========================================================================

    private static void tickHover(ActiveMount mount, MountStats stats, Entity entity) {
        entity.setGravity(false);

        Vector current = mount.getCurrentVelocity();
        Player rider = mount.getRider();
        faceRider(entity, rider, 0);

        float yaw = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);
        double glideSpeed = Math.max(stats.getFlightSpeed() * 0.45, current.clone().setY(0).length() * 0.92);
        double targetX = -Math.sin(radians) * glideSpeed;
        double targetZ =  Math.cos(radians) * glideSpeed;
        double drift   = Math.max(0.08, stats.getHoverDriftFactor());

        double newX = current.getX() + (targetX - current.getX()) * drift;
        double newZ = current.getZ() + (targetZ - current.getZ()) * drift;
        double glideSink = -Math.max(0.018, stats.getLandingDescentSpeed() * 0.22);

        mount.setCurrentVelocity(new Vector(newX, 0, newZ));
        entity.setVelocity(new Vector(newX, glideSink, newZ));

        mount.rechargeStamina(stats.getStaminaRechargeRate());
    }

    // =========================================================================
    // LAND steering
    // =========================================================================

    private static void tickLand(ActiveMount mount, MountStats stats, Player rider, Entity entity) {
        faceRider(entity, rider, 0);
        float  yaw     = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);

        double targetX = -Math.sin(radians) * stats.getMaxSpeed();
        double targetZ =  Math.cos(radians) * stats.getMaxSpeed();

        Vector current = mount.getCurrentVelocity();
        double newX = approach(current.getX(), targetX, stats.getAcceleration(), stats.getDeceleration());
        double newZ = approach(current.getZ(), targetZ, stats.getAcceleration(), stats.getDeceleration());

        double sf = Math.max(0.45, stats.getSteeringFactor());
        newX = current.getX() + (newX - current.getX()) * sf;
        newZ = current.getZ() + (newZ - current.getZ()) * sf;

        mount.setCurrentVelocity(new Vector(newX, 0, newZ));
        entity.setVelocity(new Vector(newX, entity.getVelocity().getY(), newZ));
    }

    // =========================================================================
    // SWIM steering
    // =========================================================================

    private static void tickSwim(ActiveMount mount, MountStats stats, Player rider, Entity entity) {
        faceRider(entity, rider, 0);
        float  yaw     = rider.getLocation().getYaw();
        double radians = Math.toRadians(yaw);

        double targetX = -Math.sin(radians) * stats.getSwimSpeed();
        double targetZ =  Math.cos(radians) * stats.getSwimSpeed();

        Vector current = mount.getCurrentVelocity();
        double newX = approach(current.getX(), targetX, stats.getAcceleration(), stats.getDeceleration());
        double newZ = approach(current.getZ(), targetZ, stats.getAcceleration(), stats.getDeceleration());

        mount.setCurrentVelocity(new Vector(newX, 0, newZ));
        entity.setVelocity(new Vector(newX, 0, newZ));
    }

    // =========================================================================
    // IDLE on land — decelerate to stop
    // =========================================================================

    private static void applyDeceleration(ActiveMount mount, MountStats stats, Entity entity) {
        Vector current = mount.getCurrentVelocity();
        double newX = approach(current.getX(), 0, 0, stats.getDeceleration());
        double newZ = approach(current.getZ(), 0, 0, stats.getDeceleration());
        mount.setCurrentVelocity(new Vector(newX, 0, newZ));
        entity.setVelocity(new Vector(newX, entity.getVelocity().getY(), newZ));
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    static double findGroundY(Entity entity) {
        org.bukkit.Location loc = entity.getLocation().clone();
        for (int i = 0; i < 64; i++) {
            loc.subtract(0, 1, 0);
            if (!loc.getBlock().isPassable()) return loc.getY() + 1.0;
        }
        return entity.getLocation().getY() - 64;
    }

    private static double approach(double current, double target, double accel, double decel) {
        if (current < target) return Math.min(target, current + accel);
        if (current > target) return Math.max(target, current - decel);
        return current;
    }

    private static void faceRider(Entity entity, Player rider, float pitch) {
        entity.setRotation(rider.getLocation().getYaw(), pitch);
    }
}
