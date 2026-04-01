package com.valid.me.mounts.util;

import com.valid.me.mounts.ability.DiveAbility;
import com.valid.me.mounts.ability.HopAbility;
import com.valid.me.mounts.ability.SprintAbility;
import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.core.MountRegistry;
import com.valid.me.mounts.core.MountStats;
import com.valid.me.mounts.shop.ShopEntry;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

/**
 * Built-in mount species.
 *
 * Flight model cheat sheet:
 *   takeoffClimbSpeed   — how fast it rises on TAKING_OFF (heavier = slower)
 *   takeoffClearHeight  — how high before TAKING_OFF switches to IDLE (larger = longer climb)
 *   landingDescentSpeed — how fast it drops during LANDING (heavier = faster drop)
 *   flightSpeed         — max horizontal air speed
 *   ascentRate / descentRate — b/t per pitch degree (higher = more pitch-sensitive)
 *   turnRadius          — air steering blend (like steeringFactor; lower = wider turns)
 *   hoverDriftFactor    — inertia bleed per tick while hovering (higher = faster stop)
 *   flightStamina       — seconds of ACTIVE flight before forced hover (0 = infinite)
 *   staminaRecharge     — fraction/s recharged while hovering/on-ground
 *   dealFallDamageOnLand— if true, player takes normal fall damage when LANDING touches down
 */
public class MountDefinitions {

    public static void registerAll(MountRegistry registry) {

        // ── JAGUAR ────────────────────────────────────────────────────────────
        // Very fast land mount, poor swimmer.
        // Active: Pounce (strong forward hop).
        // Price: 5000 Vault coins.
        registry.register(new MountDefinition.Builder("jaguar")
            .displayName("§6Jaguar")
            .entityType(EntityType.OCELOT)
            .stats(new MountStats.Builder()
                .baseSpeed(0.35).maxSpeed(0.70)
                .acceleration(0.06).deceleration(0.10)
                .steeringFactor(0.22).autojumpHeight(1.0)
                .swimSpeed(0.08)
                .scale(1.6).abilityCooldown(6.0)
                .build())
            .ability(new HopAbility("Pounce", 0.9, 0.55))
            .ambientSound(Sound.ENTITY_CAT_PURREOW)
            .mountSound(Sound.ENTITY_CAT_HISS)
            .dismountSound(Sound.ENTITY_CAT_AMBIENT)
            .movementParticle(Particle.CLOUD)
            .shopEntry(ShopEntry.vault(5000))
            .guiItem(new ItemStack(Material.OCELOT_SPAWN_EGG))
            .build());

        // ── ARCTIC FOX ────────────────────────────────────────────────────────
        // Same as Fox but ARCTIC variant — agile steering, dash active.
        // Price: permission node (unlocks automatically for VIP rank etc.).
        registry.register(new MountDefinition.Builder("arctic_fox")
            .displayName("§fArctic Fox")
            .entityType(EntityType.FOX)
            .entityVariant("ARCTIC")          // Fox.Type.ARCTIC
            .stats(new MountStats.Builder()
                .baseSpeed(0.28).maxSpeed(0.55)
                .acceleration(0.05).deceleration(0.09)
                .steeringFactor(0.30).autojumpHeight(1.0)
                .swimSpeed(0.16)
                .scale(1.4).abilityCooldown(5.0)
                .build())
            .ability(new HopAbility("Dash", 1.1, 0.15))
            .ambientSound(Sound.ENTITY_FOX_AMBIENT)
            .mountSound(Sound.ENTITY_FOX_AGGRO)
            .dismountSound(Sound.ENTITY_FOX_SLEEP)
            .movementParticle(Particle.SNOWFLAKE)
            .shopEntry(ShopEntry.permission("mounts.vip.arctic_fox"))
            .guiItem(new ItemStack(Material.FOX_SPAWN_EGG))
            .build());

        // ── RED FOX ──────────────────────────────────────────────────────────
        // Classic fox, cheaper than arctic.
        // Price: 2500 Vault coins.
        registry.register(new MountDefinition.Builder("fox")
            .displayName("§eFox")
            .entityType(EntityType.FOX)
            .entityVariant("RED")             // Fox.Type.RED (default but explicit)
            .stats(new MountStats.Builder()
                .baseSpeed(0.26).maxSpeed(0.50)
                .acceleration(0.05).deceleration(0.09)
                .steeringFactor(0.28).autojumpHeight(1.0)
                .swimSpeed(0.14)
                .scale(1.3).abilityCooldown(5.5)
                .build())
            .ability(new HopAbility("Quick Dash", 0.9, 0.12))
            .ambientSound(Sound.ENTITY_FOX_AMBIENT)
            .mountSound(Sound.ENTITY_FOX_AGGRO)
            .dismountSound(Sound.ENTITY_FOX_SLEEP)
            .movementParticle(Particle.CRIT)
            .shopEntry(ShopEntry.vault(2500))
            .guiItem(new ItemStack(Material.FOX_SPAWN_EGG))
            .build());

        // ── FROG ─────────────────────────────────────────────────────────────
        // Slow on land, fast swimmer, cancels fall damage.
        // Active: Leap (high vertical hop).
        // Price: 3000 Vault coins.
        registry.register(new MountDefinition.Builder("frog")
            .displayName("§aFrog")
            .entityType(EntityType.FROG)
            .entityVariant("TEMPERATE")       // Frog.Variant.TEMPERATE
            .stats(new MountStats.Builder()
                .baseSpeed(0.15).maxSpeed(0.28)
                .acceleration(0.03).deceleration(0.07)
                .steeringFactor(0.15).autojumpHeight(0)
                .swimSpeed(0.40).diveSpeed(0.30).canDive(true)
                .cancelFallDamage(true)
                .scale(2.4).abilityCooldown(4.0)
                .build())
            .ability(new HopAbility("Leap", 0.3, 1.2))
            .ambientSound(Sound.ENTITY_FROG_AMBIENT)
            .mountSound(Sound.ENTITY_FROG_STEP)
            .dismountSound(Sound.ENTITY_FROG_TONGUE)
            .movementParticle(Particle.DRIPPING_WATER)
            .shopEntry(ShopEntry.vault(3000))
            .guiItem(new ItemStack(Material.FROG_SPAWN_EGG))
            .build());

        // ── WARM FROG ────────────────────────────────────────────────────────
        // Same mechanics, warm biome variant — different aesthetic.
        // Price: CoinsEngine "gems" currency.
        registry.register(new MountDefinition.Builder("warm_frog")
            .displayName("§6Warm Frog")
            .entityType(EntityType.FROG)
            .entityVariant("WARM")            // Frog.Variant.WARM
            .stats(new MountStats.Builder()
                .baseSpeed(0.15).maxSpeed(0.28)
                .acceleration(0.03).deceleration(0.07)
                .steeringFactor(0.15).autojumpHeight(0)
                .swimSpeed(0.42).diveSpeed(0.32).canDive(true)
                .cancelFallDamage(true)
                .scale(2.4).abilityCooldown(3.8)
                .build())
            .ability(new HopAbility("Lava Leap", 0.35, 1.3))
            .ambientSound(Sound.ENTITY_FROG_AMBIENT)
            .mountSound(Sound.ENTITY_FROG_STEP)
            .dismountSound(Sound.ENTITY_FROG_TONGUE)
            .movementParticle(Particle.LAVA)
            .shopEntry(ShopEntry.coinsEngine(500, "gems"))
            .guiItem(new ItemStack(Material.FROG_SPAWN_EGG))
            .build());

        // ── DEEP DIVER ────────────────────────────────────────────────────────
        // Cold frog variant — optimised for ocean exploration.
        // Active: Dive plunge.
        // Price: CoinsEngine "gems" currency.
        registry.register(new MountDefinition.Builder("deepdiver")
            .displayName("§3Deep Diver")
            .entityType(EntityType.FROG)
            .entityVariant("COLD")            // Frog.Variant.COLD
            .stats(new MountStats.Builder()
                .baseSpeed(0.12).maxSpeed(0.22)
                .acceleration(0.02).deceleration(0.06)
                .steeringFactor(0.12).autojumpHeight(0)
                .swimSpeed(0.55).diveSpeed(0.45).canDive(true)
                .cancelFallDamage(true)
                .scale(2.8).abilityCooldown(3.0)
                .build())
            .ability(new DiveAbility(0.5))
            .ambientSound(Sound.ENTITY_FROG_AMBIENT)
            .mountSound(Sound.ENTITY_GENERIC_SPLASH)
            .dismountSound(Sound.ENTITY_FROG_STEP)
            .movementParticle(Particle.DRIPPING_WATER)
            .shopEntry(ShopEntry.coinsEngine(800, "gems"))
            .guiItem(new ItemStack(Material.FROG_SPAWN_EGG))
            .build());

        // ── GRIFFIN ───────────────────────────────────────────────────────────
        // Scaled parrot — medium-weight flier.
        // No active ability (F = takeoff).
        // Bird stats: tight turns, good stamina, moderate speed.
        // Price: 8000 Vault coins.
        registry.register(new MountDefinition.Builder("griffin")
            .displayName("§bGriffin")
            .entityType(EntityType.PARROT)
            .entityVariant("BLUE")            // Parrot.Variant.BLUE
            .stats(new MountStats.Builder()
                .canFly(true)
                .flightSpeed(0.45)
                .ascentRate(0.014).descentRate(0.013)
                .takeoffClimbSpeed(0.32).takeoffClearHeight(4.0)
                .landingDescentSpeed(0.14)
                .turnRadius(0.25)             // tight turns — bird
                .hoverDriftFactor(0.12)       // stops quickly when hovering
                .flightStamina(45).staminaRecharge(0.30)
                .maxSpeed(0.45).acceleration(0.04).deceleration(0.06)
                .steeringFactor(0.20).autojumpHeight(0)
                .scale(3.0).abilityCooldown(8.0)
                .build())
            .ambientSound(Sound.ENTITY_PARROT_AMBIENT)
            .mountSound(Sound.ENTITY_PARROT_IMITATE_PHANTOM)
            .dismountSound(Sound.ENTITY_PARROT_DEATH)
            .movementParticle(Particle.FIREFLY)
            .shopEntry(ShopEntry.vault(8000))
            .guiItem(new ItemStack(Material.PARROT_SPAWN_EGG))
            .build());

        // ── CRIMSON GRIFFIN ───────────────────────────────────────────────────
        // Red parrot — slightly faster than the blue griffin but less stamina.
        // Same entity type, different variant → two distinct mounts.
        // Price: permission (donor perk).
        registry.register(new MountDefinition.Builder("crimson_griffin")
            .displayName("§cCrimson Griffin")
            .entityType(EntityType.PARROT)
            .entityVariant("RED")             // Parrot.Variant.RED
            .stats(new MountStats.Builder()
                .canFly(true)
                .flightSpeed(0.52)
                .ascentRate(0.016).descentRate(0.015)
                .takeoffClimbSpeed(0.35).takeoffClearHeight(4.5)
                .landingDescentSpeed(0.16)
                .turnRadius(0.22)
                .hoverDriftFactor(0.14)
                .flightStamina(30).staminaRecharge(0.25)
                .maxSpeed(0.52).acceleration(0.05).deceleration(0.07)
                .steeringFactor(0.22).autojumpHeight(0)
                .scale(3.2).abilityCooldown(7.0)
                .build())
            .ambientSound(Sound.ENTITY_PARROT_AMBIENT)
            .mountSound(Sound.ENTITY_PARROT_IMITATE_PHANTOM)
            .dismountSound(Sound.ENTITY_PARROT_DEATH)
            .movementParticle(Particle.FLAME)
            .shopEntry(ShopEntry.permission("mounts.donor.crimson_griffin"))
            .guiItem(new ItemStack(Material.PARROT_SPAWN_EGG))
            .build());

        // ── DRAGON ────────────────────────────────────────────────────────────
        // Ender Dragon scale — heavy flier, powerful, low maneuverability.
        // Slow takeoff, wide turns, high stamina drain.
        // Landing deals fall damage (controlled descent still hurts — it's a dragon).
        // Active: Wing Smash (massive forward + down burst).
        // Price: 50 000 Vault coins — late-game prestige mount.
        registry.register(new MountDefinition.Builder("dragon")
            .displayName("§5§lDragon")
            .entityType(EntityType.ENDER_DRAGON)
            .stats(new MountStats.Builder()
                .canFly(true)
                .flightSpeed(0.65)
                .ascentRate(0.008).descentRate(0.010) // slow pitch response — heavy body
                .takeoffClimbSpeed(0.18)              // slow, powerful climb
                .takeoffClearHeight(6.0)              // needs more runway to lift off
                .landingDescentSpeed(0.28)            // fast controlled descent
                .turnRadius(0.10)                     // very wide turns
                .hoverDriftFactor(0.04)               // high inertia, drifts a long time
                .flightStamina(60).staminaRecharge(0.15) // long stamina, slow recharge
                .dealFallDamageOnLand(true)           // landing hurts — it's a dragon
                .maxSpeed(0.65).acceleration(0.03).deceleration(0.04)
                .steeringFactor(0.10).autojumpHeight(0)
                .cancelFallDamage(false)
                .scale(0.6)     // ender dragon is huge; 0.6 brings it to rideable size
                .abilityCooldown(12.0)
                .build())
            .ability(new HopAbility("Wing Smash", 1.4, -0.6)) // forward burst + slight dive
            .ambientSound(Sound.ENTITY_ENDER_DRAGON_AMBIENT)
            .mountSound(Sound.ENTITY_ENDER_DRAGON_GROWL)
            .dismountSound(Sound.ENTITY_ENDER_DRAGON_FLAP)
            .movementParticle(Particle.DRAGON_BREATH)
            .shopEntry(ShopEntry.vault(50000))
            .guiItem(new ItemStack(Material.DRAGON_EGG))
            .build());

        // ── STAG ──────────────────────────────────────────────────────────────
        // Agile land mount with burst sprint.
        // Shows how to use simple Material icon key mapping in the shop.
        registry.register(new MountDefinition.Builder("stag")
            .displayName("§2Stag")
            .entityType(EntityType.HORSE)
            .stats(new MountStats.Builder()
                .baseSpeed(0.26).maxSpeed(0.58)
                .acceleration(0.055).deceleration(0.09)
                .steeringFactor(0.25).autojumpHeight(1.2)
                .swimSpeed(0.16)
                .scale(1.45).abilityCooldown(5.0)
                .build())
            .ability(new SprintAbility("Forest Rush", 1.15))
            .ambientSound(Sound.ENTITY_HORSE_AMBIENT)
            .mountSound(Sound.ENTITY_HORSE_GALLOP)
            .dismountSound(Sound.ENTITY_HORSE_BREATHE)
            .movementParticle(Particle.FALLING_SPORE_BLOSSOM)
            .shopEntry(ShopEntry.vault(4500))
            .guiIconKey("material:WARPED_FUNGUS_ON_A_STICK")
            .guiItem(new ItemStack(Material.HORSE_SPAWN_EGG))
            .build());

        // ── VOID RAY ──────────────────────────────────────────────────────────
        // Premium flier with optional ItemsAdder icon.
        registry.register(new MountDefinition.Builder("void_ray")
            .displayName("§5Void Ray")
            .entityType(EntityType.PHANTOM)
            .stats(new MountStats.Builder()
                .canFly(true)
                .flightSpeed(0.58)
                .ascentRate(0.012).descentRate(0.012)
                .takeoffClimbSpeed(0.28).takeoffClearHeight(4.0)
                .landingDescentSpeed(0.18)
                .turnRadius(0.20)
                .hoverDriftFactor(0.10)
                .flightStamina(40).staminaRecharge(0.22)
                .maxSpeed(0.58).acceleration(0.045).deceleration(0.05)
                .steeringFactor(0.20).autojumpHeight(0)
                .scale(0.9).abilityCooldown(8.0)
                .build())
            .ability(new SprintAbility("Phase Burst", 1.35))
            .ambientSound(Sound.ENTITY_PHANTOM_AMBIENT)
            .mountSound(Sound.ENTITY_PHANTOM_FLAP)
            .dismountSound(Sound.ENTITY_PHANTOM_HURT)
            .movementParticle(Particle.PORTAL)
            .shopEntry(ShopEntry.coinsEngine(1200, "gems"))
            .guiIconKey("itemsadder:mounts:void_ray")
            .guiItem(new ItemStack(Material.PHANTOM_SPAWN_EGG))
            .build());
    }
}
