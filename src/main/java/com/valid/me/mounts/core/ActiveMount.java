package com.valid.me.mounts.core;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Runtime state for a player currently riding a mount.
 */
public class ActiveMount {

    private final MountDefinition definition;
    private final Entity mountEntity;
    private final Player rider;

    private MountState state = MountState.IDLE;

    // Velocity accumulator
    private Vector currentVelocity = new Vector(0, 0, 0);

    // Ability cooldown
    private long lastAbilityUseMs = 0L;

    // Double-shift detection
    private long lastShiftMs = 0L;
    private static final long DOUBLE_SHIFT_WINDOW_MS = 400;

    // Flight stamina (seconds, tracked in ticks by MovementTask)
    // flightStaminaTicks counts DOWN from max; recharges when on ground or idle
    private double flightStaminaTicks = -1; // -1 = not yet initialised

    // Landing: tracks last recorded height during LANDING phase to detect touchdown
    private double landingPrevY = Double.MAX_VALUE;
    private int passengerGraceTicks = 12;

    public ActiveMount(MountDefinition definition, Entity mountEntity, Player rider) {
        this.definition  = definition;
        this.mountEntity = mountEntity;
        this.rider       = rider;
        if (definition.getStats().getFlightStaminaSeconds() > 0) {
            this.flightStaminaTicks = definition.getStats().getFlightStaminaSeconds() * 20.0;
        }
    }

    // =========================================================================
    // Shift / Gear-box
    // =========================================================================

    /**
     * Called on every VehicleExitEvent (shift press).
     * Returns true = real dismount, false = state transition.
     */
    public boolean handleShiftInput() {
        long now = System.currentTimeMillis();
        boolean isDouble = (now - lastShiftMs) < DOUBLE_SHIFT_WINDOW_MS;
        lastShiftMs = now;

        if (isDouble) {
            state = MountState.DISMOUNTING;
            return true;
        }

        // Single shift — state machine for flying vs land
        MountStats stats = definition.getStats();
        if (stats.canFly()) {
            switch (state) {
                case ACTIVE   -> state = MountState.LANDING;
                case IDLE     -> state = isGrounded() ? MountState.TAKING_OFF : MountState.LANDING;
                case TAKING_OFF -> state = MountState.LANDING; // abort takeoff, land
                case LANDING  -> state = MountState.TAKING_OFF; // abort landing, go up
                default       -> {}
            }
        } else {
            state = (state == MountState.ACTIVE) ? MountState.IDLE : MountState.ACTIVE;
        }
        return false;
    }

    // =========================================================================
    // Stamina
    // =========================================================================

    public boolean hasFlightStamina() {
        return flightStaminaTicks < 0 || flightStaminaTicks > 0;
    }

    /** Called each tick while in ACTIVE flight. Returns true if stamina just ran out. */
    public boolean drainStamina() {
        if (flightStaminaTicks < 0) return false; // infinite
        flightStaminaTicks -= 1;
        if (flightStaminaTicks <= 0) {
            flightStaminaTicks = 0;
            return true; // ran out this tick
        }
        return false;
    }

    /** Called each tick while on ground or hovering. */
    public void rechargeStamina(double rechargeRate) {
        if (flightStaminaTicks < 0) return;
        double max = definition.getStats().getFlightStaminaSeconds() * 20.0;
        flightStaminaTicks = Math.min(max, flightStaminaTicks + (rechargeRate * 20.0 / 20.0));
    }

    /** 0-1, proportion of stamina remaining. */
    public double getStaminaFraction() {
        if (flightStaminaTicks < 0) return 1.0;
        double max = definition.getStats().getFlightStaminaSeconds() * 20.0;
        return max <= 0 ? 1.0 : Math.max(0, flightStaminaTicks / max);
    }

    // =========================================================================
    // Ability
    // =========================================================================

    public boolean isAbilityReady() {
        if (!definition.hasAbility()) return false;
        double cooldownMs = definition.getStats().getAbilityCooldownSeconds() * 1000.0;
        return (System.currentTimeMillis() - lastAbilityUseMs) >= cooldownMs;
    }

    public void markAbilityUsed() {
        lastAbilityUseMs = System.currentTimeMillis();
    }

    public double getAbilityCooldownProgress() {
        double cooldownMs = definition.getStats().getAbilityCooldownSeconds() * 1000.0;
        return Math.min(1.0, (System.currentTimeMillis() - lastAbilityUseMs) / cooldownMs);
    }

    // =========================================================================
    // Grounded / Landing helpers
    // =========================================================================

    /** True when entity is within 0.25 blocks of solid ground. */
    public boolean isGrounded() {
        Location loc = mountEntity.getLocation();
        Block below  = loc.clone().subtract(0, 0.25, 0).getBlock();
        return !below.isPassable();
    }

    /** Called each tick in LANDING state. Returns true when touchdown is detected. */
    public boolean checkLandingTouchdown() {
        double y = mountEntity.getLocation().getY();
        boolean grounded = isGrounded();
        // Also detect if vertical movement has nearly stopped near ground
        double vy = mountEntity.getVelocity().getY();
        boolean stalled = Math.abs(vy) < 0.05 && grounded;
        landingPrevY = y;
        return stalled || grounded;
    }

    // =========================================================================
    // Getters / Setters
    // =========================================================================

    public MountDefinition getDefinition()          { return definition; }
    public Entity getMountEntity()                   { return mountEntity; }
    public Player getRider()                         { return rider; }
    public MountState getState()                     { return state; }
    public void setState(MountState state)           { this.state = state; }
    public Vector getCurrentVelocity()               { return currentVelocity.clone(); }
    public void setCurrentVelocity(Vector velocity)  { this.currentVelocity = velocity; }

    public boolean isActive()     { return state == MountState.ACTIVE; }
    public boolean isIdle()       { return state == MountState.IDLE; }
    public boolean isTakingOff()  { return state == MountState.TAKING_OFF; }
    public boolean isLanding()    { return state == MountState.LANDING; }
    public boolean isDismounting(){ return state == MountState.DISMOUNTING; }
    public boolean isAirborne()   { return !isGrounded(); }

    public boolean hasPassengerGrace() { return passengerGraceTicks > 0; }
    public void tickPassengerGrace() {
        if (passengerGraceTicks > 0) passengerGraceTicks--;
    }
}
