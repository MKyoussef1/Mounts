package com.valid.me.mounts.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Central registry for all registered mount types.
 * Populated at startup in Mounts.java.
 */
public class MountRegistry {

    private final Map<String, MountDefinition> registry = new LinkedHashMap<>();

    public void register(MountDefinition def) {
        registry.put(def.getId().toLowerCase(), def);
    }

    public Optional<MountDefinition> get(String id) {
        return Optional.ofNullable(registry.get(id.toLowerCase()));
    }

    public Collection<MountDefinition> all() {
        return Collections.unmodifiableCollection(registry.values());
    }

    public boolean isRegistered(String id) {
        return registry.containsKey(id.toLowerCase());
    }
}
