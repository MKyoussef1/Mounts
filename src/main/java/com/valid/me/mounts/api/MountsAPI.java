package com.valid.me.mounts.api;

import com.valid.me.mounts.Mounts;
import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountDefinition;
import com.valid.me.mounts.core.MountManager;
import com.valid.me.mounts.core.MountRegistry;
import com.valid.me.mounts.shop.PlayerMountData;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Public API for the Mounts plugin.
 *
 * External plugins depend on this plugin and use MountsAPI to:
 *   - Summon / dismount players
 *   - Register custom mount definitions
 *   - Query riding state
 *   - Grant mount ownership programmatically
 *   - Implement mount abilities (via {@link com.valid.me.mounts.ability.MountAbility})
 *   - Listen to {@link MountEvent} for lifecycle hooks
 *
 * Obtaining the instance:
 * <pre>
 *   MountsAPI api = MountsAPI.get();
 * </pre>
 *
 * Usage example — summon a player onto a "dragon" mount:
 * <pre>
 *   MountsAPI.get().summon(player, "dragon");
 * </pre>
 *
 * Implementing a custom ability:
 * <pre>
 *   public class TeleportAbility implements MountAbility {
 *       {@literal @}Override public void execute(ActiveMount mount) {
 *           mount.getRider().teleport(someLocation);
 *       }
 *       {@literal @}Override public String getName() { return "Blink"; }
 *   }
 * </pre>
 *
 * Registering a new mount at runtime (e.g. from another plugin's onEnable):
 * <pre>
 *   MountsAPI.get().getRegistry().register(
 *       new MountDefinition.Builder("phoenix")
 *           .entityType(EntityType.CHICKEN)
 *           .stats(new MountStats.Builder().canFly(true).flightSpeed(0.6).build())
 *           .ability(new FireNovaAbility())
 *           .build()
 *   );
 * </pre>
 */
public final class MountsAPI {

    private static MountsAPI instance;

    private final Mounts          plugin;
    private final MountManager    mountManager;
    private final MountRegistry   registry;
    private final PlayerMountData playerData;

    /** Called internally by Mounts.java during onEnable. */
    public static void init(Mounts plugin) {
        instance = new MountsAPI(plugin);
    }

    private MountsAPI(Mounts plugin) {
        this.plugin      = plugin;
        this.mountManager = plugin.getMountManager();
        this.registry    = plugin.getMountRegistry();
        this.playerData  = plugin.getPlayerMountData();
    }

    /**
     * Returns the singleton API instance.
     * @throws IllegalStateException if the Mounts plugin is not loaded.
     */
    public static MountsAPI get() {
        if (instance == null)
            throw new IllegalStateException("MountsAPI is not initialised — is the Mounts plugin loaded?");
        return instance;
    }

    // =========================================================================
    // Mount management
    // =========================================================================

    /**
     * Summons the given mount for the player.
     * Fires a cancellable {@link MountEvent} of type SUMMON before spawning.
     *
     * @return the created ActiveMount, or empty if cancelled or mount id not found
     */
    public Optional<ActiveMount> summon(Player player, String mountId) {
        Optional<MountDefinition> def = registry.get(mountId);
        if (def.isEmpty()) return Optional.empty();

        MountEvent event = new MountEvent(MountEvent.Type.SUMMON, player, def.get(), null);
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) return Optional.empty();

        return Optional.of(mountManager.summon(player, def.get()));
    }

    /**
     * Dismounts the player's current mount.
     * No-op if the player is not riding.
     */
    public void dismount(Player player) {
        mountManager.dismount(player);
    }

    /**
     * Returns the player's current active mount, if any.
     */
    public Optional<ActiveMount> getActiveMount(Player player) {
        return mountManager.getActiveMount(player);
    }

    /**
     * Returns true if the player is currently riding any mount.
     */
    public boolean isRiding(Player player) {
        return mountManager.isRiding(player);
    }

    /**
     * Returns all currently active mounts across all online players.
     */
    public Collection<ActiveMount> getAllActiveMounts() {
        return mountManager.allActiveMounts();
    }

    // =========================================================================
    // Registry
    // =========================================================================

    /**
     * Returns the mount registry. Use this to register custom mount types.
     */
    public MountRegistry getRegistry() {
        return registry;
    }

    /**
     * Shorthand: look up a mount definition by id.
     */
    public Optional<MountDefinition> getDefinition(String mountId) {
        return registry.get(mountId);
    }

    // =========================================================================
    // Ownership
    // =========================================================================

    /**
     * Grants the player ownership of the given mount (as if they purchased it).
     * Idempotent — calling multiple times has no additional effect.
     */
    public void grantMount(UUID playerUuid, String mountId) {
        playerData.addOwnedMount(playerUuid, mountId);
    }

    /**
     * Returns true if the player owns this mount (via purchase, permission, or API grant).
     */
    public boolean ownsMount(UUID playerUuid, String mountId) {
        return playerData.ownsMount(playerUuid, mountId);
    }

    /**
     * Returns the set of mount ids this player has purchased.
     * Permission-gated and free mounts are not included here.
     */
    public java.util.Set<String> getOwnedMounts(UUID playerUuid) {
        return playerData.getOwnedMounts(playerUuid);
    }
}
