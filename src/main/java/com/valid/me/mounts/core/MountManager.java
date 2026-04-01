package com.valid.me.mounts.core;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.api.MountEvent;
import com.valid.me.mounts.fx.MountFX;
import com.valid.me.mounts.fx.ScaleUtil;
import com.valid.me.mounts.fx.SummonAnimation;
import com.valid.me.mounts.util.EntityVariantUtil;
import com.valid.me.mounts.util.MountTag;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spawns, tracks, and removes active mounts.
 *
 * On summon:
 *  - Fires MountEvent(SUMMON) — callers should check this event before calling summon()
 *    (MountsAPI.summon() handles this; direct callers should fire it themselves)
 *  - Tags the entity with MountTag for orphan detection
 *  - Applies entity variant (fox type, frog variant, etc.)
 *  - Plays summon animation
 *  - Seats rider after a short delay
 *
 * On dismount:
 *  - Clears NBT tag, ejects rider, re-enables gravity, removes entity
 *  - Fires MountEvent(DISMOUNT)
 *  - Plays dismount FX
 */
public class MountManager {

    private final Mounts plugin;
    private final Map<UUID, ActiveMount> activeMounts = new ConcurrentHashMap<>();

    public MountManager(Mounts plugin) {
        this.plugin = plugin;
    }

    // =========================================================================
    // Summon
    // =========================================================================

    public ActiveMount summon(Player player, MountDefinition def) {
        Location loc = player.getLocation();

        Entity entity = loc.getWorld().spawnEntity(loc, def.getEntityType());
        entity.setCustomName(def.getDisplayName());
        entity.setCustomNameVisible(true);
        entity.setSilent(true);
        entity.setInvulnerable(true);
        entity.setPersistent(false);
        if (entity instanceof LivingEntity living) {
            living.setAI(false);
        }

        // Apply entity variant (fox type, frog variant, cat type, etc.)
        def.getEntityVariant().ifPresent(v -> EntityVariantUtil.apply(entity, v));

        // NBT tag before animation — crash during animation still leaves a cleanable orphan
        MountTag.tag(entity, def.getId());

        // Summon animation handles initial scale (0 → final)
        SummonAnimation.play(entity, def, plugin);

        // Seat after a short delay so the animation has a moment to start
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (entity.isValid() && player.isOnline()) {
                entity.addPassenger(player);
            }
        }, 6L);

        ActiveMount active = new ActiveMount(def, entity, player);
        activeMounts.put(player.getUniqueId(), active);

        // Fire lifecycle event (SUMMON already fired by MountsAPI if used; this is for direct calls)
        plugin.getServer().getPluginManager().callEvent(
            new MountEvent(MountEvent.Type.SUMMON, player, def, active));

        return active;
    }

    // =========================================================================
    // Dismount
    // =========================================================================

    public void dismount(Player player) {
        ActiveMount active = activeMounts.remove(player.getUniqueId());
        if (active == null) return;

        Entity entity = active.getMountEntity();
        MountTag.clear(entity);
        entity.eject();
        entity.setGravity(true);
        if (entity.isValid()) entity.remove();

        if (player.isOnline()) {
            MountFX.playDismountSound(player, active.getDefinition());
            MountFX.playDismountParticles(player.getLocation(), active.getDefinition());
        }

        plugin.getServer().getPluginManager().callEvent(
            new MountEvent(MountEvent.Type.DISMOUNT, player, active.getDefinition(), active));
    }

    /** Removes all active mounts. Called on disable / reload. */
    public void dismountAll() {
        for (ActiveMount active : activeMounts.values()) {
            Entity entity = active.getMountEntity();
            MountTag.clear(entity);
            entity.eject();
            entity.setGravity(true);
            if (entity.isValid()) entity.remove();
        }
        activeMounts.clear();
    }

    // =========================================================================
    // Query
    // =========================================================================

    public Optional<ActiveMount> getActiveMount(Player player) {
        return Optional.ofNullable(activeMounts.get(player.getUniqueId()));
    }

    public Optional<ActiveMount> getActiveMountByEntityId(int entityId) {
        return activeMounts.values().stream()
            .filter(m -> m.getMountEntity().getEntityId() == entityId)
            .findFirst();
    }

    public boolean isRiding(Player player) {
        return activeMounts.containsKey(player.getUniqueId());
    }

    public Collection<ActiveMount> allActiveMounts() {
        return Collections.unmodifiableCollection(activeMounts.values());
    }
}
