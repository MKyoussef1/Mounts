package com.valid.me.mounts.ability;

import com.valid.me.mounts.core.ActiveMount;

/**
 * Passive ability — cancels fall damage for the rider.
 * The actual damage cancellation is handled in MountListener via
 * checking whether the rider's mount definition has this ability type.
 *
 * Calling execute() is a no-op since this is purely passive.
 */
public class NoFallAbility implements MountAbility {

    @Override
    public void execute(ActiveMount mount) {
        // Passive — no on-demand activation
    }

    @Override
    public String getName() { return "Soft Landing"; }
}
