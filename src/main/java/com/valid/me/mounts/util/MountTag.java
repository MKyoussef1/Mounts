package com.valid.me.mounts.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Writes a persistent NBT tag onto mount entities so they can be identified
 * and cleaned up after a server crash (orphan sweep on startup).
 *
 * Tag key: mounts:mount_id
 * Tag value: the mount type id string (e.g. "jaguar")
 */
public class MountTag {

    private static NamespacedKey key;

    public static void init(JavaPlugin plugin) {
        key = new NamespacedKey(plugin, "mount_id");
    }

    /** Stamp the entity with the mount type id. */
    public static void tag(Entity entity, String mountId) {
        entity.getPersistentDataContainer().set(key, PersistentDataType.STRING, mountId);
    }

    /** Remove the tag (clean dismount). */
    public static void clear(Entity entity) {
        entity.getPersistentDataContainer().remove(key);
    }

    /** Returns true if this entity carries a mounts plugin tag. */
    public static boolean isTagged(Entity entity) {
        return entity.getPersistentDataContainer().has(key, PersistentDataType.STRING);
    }

    /** Returns the stored mount id, or null if not tagged. */
    public static String getMountId(Entity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (!pdc.has(key, PersistentDataType.STRING)) return null;
        return pdc.get(key, PersistentDataType.STRING);
    }
}
