package com.valid.me.mounts.core;

/**
 * All numerical stats for a mount type.
 * Units: speed in blocks/tick, acceleration in blocks/tick², angles in degrees.
 *
 * Flight model:
 *   - takeoffClimbSpeed:   upward velocity during TAKING_OFF phase
 *   - takeoffClearHeight:  AGL height to reach before TAKING_OFF → IDLE
 *   - landingDescentSpeed: downward velocity during LANDING phase (positive = down)
 *   - flightStaminaSeconds: seconds of continuous ACTIVE flight before forced hover
 *   - staminaRechargeRate: fraction of stamina recovered per second while not flying
 *   - hoverDriftFactor:    0-1, how much inertia bleeds off while hovering (0 = instant stop)
 *   - turnRadius:          how tightly the mount can bank in the air (lower = tighter)
 *
 * Heavy mounts like dragons have high takeoffClimbSpeed but poor turnRadius and
 * high staminaDrain; birds have low mass, tight turns, and great stamina.
 */
public class MountStats {

    // --- Land ---
    private final double baseSpeed;
    private final double maxSpeed;
    private final double acceleration;
    private final double deceleration;
    private final double steeringFactor;
    private final double autojumpHeight;

    // --- Water ---
    private final double swimSpeed;
    private final double diveSpeed;
    private final boolean canDive;

    // --- Air: movement ---
    private final boolean canFly;
    private final double flightSpeed;
    private final double ascentRate;
    private final double descentRate;
    private final double takeoffClimbSpeed;
    private final double takeoffClearHeight;
    private final double landingDescentSpeed;
    private final double turnRadius;          // steering factor while airborne (0-1)
    private final double hoverDriftFactor;    // decel applied each tick while hovering

    // --- Air: stamina ---
    private final double flightStaminaSeconds;  // 0 = infinite
    private final double staminaRechargeRate;   // fraction/sec recharged while grounded/idle

    // --- Misc ---
    private final double scale;
    private final boolean cancelFallDamage;
    private final boolean dealFallDamageOnLand; // player takes fall damage when landing from air
    private final double abilityCooldownSeconds;

    private MountStats(Builder b) {
        this.baseSpeed            = b.baseSpeed;
        this.maxSpeed             = b.maxSpeed;
        this.acceleration         = b.acceleration;
        this.deceleration         = b.deceleration;
        this.steeringFactor       = b.steeringFactor;
        this.autojumpHeight       = b.autojumpHeight;
        this.swimSpeed            = b.swimSpeed;
        this.diveSpeed            = b.diveSpeed;
        this.canDive              = b.canDive;
        this.canFly               = b.canFly;
        this.flightSpeed          = b.flightSpeed;
        this.ascentRate           = b.ascentRate;
        this.descentRate          = b.descentRate;
        this.takeoffClimbSpeed    = b.takeoffClimbSpeed;
        this.takeoffClearHeight   = b.takeoffClearHeight;
        this.landingDescentSpeed  = b.landingDescentSpeed;
        this.turnRadius           = b.turnRadius;
        this.hoverDriftFactor     = b.hoverDriftFactor;
        this.flightStaminaSeconds = b.flightStaminaSeconds;
        this.staminaRechargeRate  = b.staminaRechargeRate;
        this.scale                = b.scale;
        this.cancelFallDamage     = b.cancelFallDamage;
        this.dealFallDamageOnLand = b.dealFallDamageOnLand;
        this.abilityCooldownSeconds = b.abilityCooldownSeconds;
    }

    public double getBaseSpeed()              { return baseSpeed; }
    public double getMaxSpeed()               { return maxSpeed; }
    public double getAcceleration()           { return acceleration; }
    public double getDeceleration()           { return deceleration; }
    public double getSteeringFactor()         { return steeringFactor; }
    public double getAutojumpHeight()         { return autojumpHeight; }
    public double getSwimSpeed()              { return swimSpeed; }
    public double getDiveSpeed()              { return diveSpeed; }
    public boolean canDive()                  { return canDive; }
    public boolean canFly()                   { return canFly; }
    public double getFlightSpeed()            { return flightSpeed; }
    public double getAscentRate()             { return ascentRate; }
    public double getDescentRate()            { return descentRate; }
    public double getTakeoffClimbSpeed()      { return takeoffClimbSpeed; }
    public double getTakeoffClearHeight()     { return takeoffClearHeight; }
    public double getLandingDescentSpeed()    { return landingDescentSpeed; }
    public double getTurnRadius()             { return turnRadius; }
    public double getHoverDriftFactor()       { return hoverDriftFactor; }
    public double getFlightStaminaSeconds()   { return flightStaminaSeconds; }
    public double getStaminaRechargeRate()    { return staminaRechargeRate; }
    public double getScale()                  { return scale; }
    public boolean cancelsFallDamage()        { return cancelFallDamage; }
    public boolean dealsFallDamageOnLand()    { return dealFallDamageOnLand; }
    public double getAbilityCooldownSeconds() { return abilityCooldownSeconds; }

    // -------------------------------------------------------------------------
    public static class Builder {
        private double baseSpeed            = 0.25;
        private double maxSpeed             = 0.50;
        private double acceleration         = 0.04;
        private double deceleration         = 0.08;
        private double steeringFactor       = 0.18;
        private double autojumpHeight       = 1.0;
        private double swimSpeed            = 0.18;
        private double diveSpeed            = 0.10;
        private boolean canDive             = false;
        private boolean canFly              = false;
        private double flightSpeed          = 0.35;
        private double ascentRate           = 0.012;
        private double descentRate          = 0.012;
        private double takeoffClimbSpeed    = 0.28;
        private double takeoffClearHeight   = 3.5;
        private double landingDescentSpeed  = 0.18;
        private double turnRadius           = 0.20;
        private double hoverDriftFactor     = 0.08;
        private double flightStaminaSeconds = 0;     // 0 = infinite
        private double staminaRechargeRate  = 0.25;  // 25% per second
        private double scale                = 1.0;
        private boolean cancelFallDamage    = false;
        private boolean dealFallDamageOnLand = false;
        private double abilityCooldownSeconds = 5.0;

        public Builder baseSpeed(double v)            { baseSpeed = v;             return this; }
        public Builder maxSpeed(double v)             { maxSpeed = v;              return this; }
        public Builder acceleration(double v)         { acceleration = v;          return this; }
        public Builder deceleration(double v)         { deceleration = v;          return this; }
        public Builder steeringFactor(double v)       { steeringFactor = v;        return this; }
        public Builder autojumpHeight(double v)       { autojumpHeight = v;        return this; }
        public Builder swimSpeed(double v)            { swimSpeed = v;             return this; }
        public Builder diveSpeed(double v)            { diveSpeed = v;             return this; }
        public Builder canDive(boolean v)             { canDive = v;               return this; }
        public Builder canFly(boolean v)              { canFly = v;                return this; }
        public Builder flightSpeed(double v)          { flightSpeed = v;           return this; }
        public Builder ascentRate(double v)           { ascentRate = v;            return this; }
        public Builder descentRate(double v)          { descentRate = v;           return this; }
        public Builder takeoffClimbSpeed(double v)    { takeoffClimbSpeed = v;     return this; }
        public Builder takeoffClearHeight(double v)   { takeoffClearHeight = v;    return this; }
        public Builder landingDescentSpeed(double v)  { landingDescentSpeed = v;   return this; }
        public Builder turnRadius(double v)           { turnRadius = v;            return this; }
        public Builder hoverDriftFactor(double v)     { hoverDriftFactor = v;      return this; }
        public Builder flightStamina(double secs)     { flightStaminaSeconds = secs; return this; }
        public Builder staminaRecharge(double rate)   { staminaRechargeRate = rate;  return this; }
        public Builder scale(double v)                { scale = v;                 return this; }
        public Builder cancelFallDamage(boolean v)    { cancelFallDamage = v;      return this; }
        public Builder dealFallDamageOnLand(boolean v){ dealFallDamageOnLand = v;  return this; }
        public Builder abilityCooldown(double secs)   { abilityCooldownSeconds = secs; return this; }

        public MountStats build() { return new MountStats(this); }
    }
}
