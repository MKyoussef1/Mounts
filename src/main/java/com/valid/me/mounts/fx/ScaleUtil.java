package com.valid.me.mounts.fx;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.attribute.Attributes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAttributes;
import org.bukkit.entity.Entity;

import java.util.Collections;
import java.util.List;

/**
 * Sends a WrapperPlayServerUpdateAttributes packet to all online players
 * to change the visual scale of a mount entity without altering its hit-box.
 *
 * Requires PacketEvents on the classpath.
 */
public class ScaleUtil {

    /**
     * Broadcast the GENERIC_SCALE attribute to every player so they see the
     * scaled entity. Call once after summoning the mount.
     *
     * @param entity target entity
     * @param scale  multiplier (1.0 = normal, 2.0 = double size)
     */
    public static void setScale(Entity entity, double scale) {
        if (scale == 1.0) return; // no change needed

        // Build the attribute property list
        WrapperPlayServerUpdateAttributes.Property scaleProp =
            new WrapperPlayServerUpdateAttributes.Property(
                Attributes.GENERIC_SCALE,
                scale,
                Collections.emptyList()
            );

        WrapperPlayServerUpdateAttributes packet =
            new WrapperPlayServerUpdateAttributes(entity.getEntityId(), List.of(scaleProp));

        // Broadcast to all players in the entity's world
        entity.getWorld().getPlayers().forEach(p ->
            PacketEvents.getAPI().getPlayerManager().sendPacket(p, packet)
        );
    }
}
