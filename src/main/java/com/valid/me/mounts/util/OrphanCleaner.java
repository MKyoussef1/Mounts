package com.valid.me.mounts.util;

import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * Sweeps every loaded world on plugin enable and removes any entity that
 * carries the mounts NBT tag but has no rider.
 *
 * These are "orphans" — mount entities that survived a server crash
 * (normal dismount/disable removes them; crash does not).
 *
 * Run synchronously on the main thread during onEnable, before the
 * movement task starts.
 */
public class OrphanCleaner {

    public static void sweep(JavaPlugin plugin) {
        Logger log = plugin.getLogger();
        int removed = 0;

        for (World world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!MountTag.isTagged(entity)) continue;

                // If any passenger is present, the entity is a live mount
                // that was somehow re-loaded mid-session — still kill it;
                // the rider will be safely ejected.
                if (!entity.getPassengers().isEmpty()) {
                    entity.eject();
                }

                entity.remove();
                removed++;
                log.info("[OrphanCleaner] Removed orphaned mount entity "
                    + entity.getType() + " (id=" + entity.getEntityId()
                    + ", mount_id=" + MountTag.getMountId(entity) + ")"
                    + " in world " + world.getName());
            }
        }

        if (removed > 0) {
            log.warning("[OrphanCleaner] Removed " + removed
                + " orphaned mount(s). This usually means the server crashed last session.");
        } else {
            log.info("[OrphanCleaner] No orphaned mounts found.");
        }
    }
}
