package com.valid.me.mounts.api;

import com.valid.me.mounts.core.ActiveMount;
import com.valid.me.mounts.core.MountDefinition;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Fired for every significant mount lifecycle action.
 * External plugins listen for this to react to mount events.
 *
 * Cancellable events:
 *   SUMMON   — cancel to prevent a player from summoning a mount
 *   ABILITY  — cancel to prevent an ability from firing
 *
 * Non-cancellable:
 *   DISMOUNT, STATE_CHANGE
 */
public class MountEvent extends Event implements Cancellable {

    public enum Type {
        /** A player is about to summon a mount. Cancellable. */
        SUMMON,
        /** A player dismounted (real dismount, all causes). */
        DISMOUNT,
        /** A player's mount state changed (TAKING_OFF, LANDING, IDLE, ACTIVE). */
        STATE_CHANGE,
        /** A player triggered their mount's active ability. Cancellable. */
        ABILITY
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final Type           type;
    private final Player         player;
    private final MountDefinition definition;
    private final ActiveMount    activeMount; // null during SUMMON (mount not yet created)
    private boolean cancelled = false;

    public MountEvent(Type type, Player player, MountDefinition definition, ActiveMount activeMount) {
        this.type        = type;
        this.player      = player;
        this.definition  = definition;
        this.activeMount = activeMount;
    }

    public Type getType()                    { return type; }
    public Player getPlayer()               { return player; }
    public MountDefinition getDefinition()  { return definition; }
    /** May be null for SUMMON events (mount entity not yet spawned). */
    public ActiveMount getActiveMount()     { return activeMount; }

    @Override public boolean isCancelled()         { return cancelled; }
    @Override public void setCancelled(boolean c)  { this.cancelled = c; }

    @Override public HandlerList getHandlers()      { return HANDLERS; }
    public static HandlerList getHandlerList()      { return HANDLERS; }
}
