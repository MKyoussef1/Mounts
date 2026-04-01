package com.valid.me.mounts.shop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Flat-file YAML persistence for player-owned mounts.
 *
 * Format:
 *   players:
 *     <uuid>:
 *       owned: [jaguar, frog, griffin]
 *
 * Mount ownership is write-once; once purchased it is never removed.
 * Permission-gated mounts don't need an entry here — the permission is the gate.
 */
public class PlayerMountData {

    private final File dataFile;
    private YamlConfiguration config;

    public PlayerMountData(JavaPlugin plugin) {
        dataFile = new File(plugin.getDataFolder(), "player_mounts.yml");
    }

    public void load() {
        if (!dataFile.exists()) {
            dataFile.getParentFile().mkdirs();
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        config = YamlConfiguration.loadConfiguration(dataFile);
    }

    public void save() {
        try {
            config.save(dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Returns the set of mount ids the player has purchased. */
    public Set<String> getOwnedMounts(UUID uuid) {
        String path = "players." + uuid + ".owned";
        if (!config.contains(path)) return Collections.emptySet();
        return new HashSet<>(config.getStringList(path));
    }

    /** Records a new mount purchase. Idempotent. */
    public void addOwnedMount(UUID uuid, String mountId) {
        String path = "players." + uuid + ".owned";
        Set<String> current = new HashSet<>(config.getStringList(path));
        current.add(mountId.toLowerCase());
        config.set(path, current.stream().toList());
        save();
    }

    /** Returns true if this player already owns the given mount. */
    public boolean ownsMount(UUID uuid, String mountId) {
        return getOwnedMounts(uuid).contains(mountId.toLowerCase());
    }
}
