package com.valid.me.mounts.ability;

import com.valid.me.mounts.core.ActiveMount;

/**
 * A pluggable ability triggered by the player pressing F (swap hand / item swap event).
 */
public interface MountAbility {

    /**
     * Execute the ability.
     * Only called when the cooldown is ready; cooldown is marked by MountManager after this.
     *
     * @param mount the currently active mount
     */
    void execute(ActiveMount mount);

    /**
     * Human-readable name shown to the player in the ability bar.
     */
    String getName();
}
