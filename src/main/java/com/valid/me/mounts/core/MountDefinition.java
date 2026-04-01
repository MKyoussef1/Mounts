package com.valid.me.mounts.core;

import com.valid.me.mounts.ability.MountAbility;
import com.valid.me.mounts.shop.ShopEntry;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;


import java.util.Optional;

/**
 * Immutable blueprint for a mount species.
 *
 * New fields vs previous version:
 *   entityVariant — fox type, frog variant, cat type, etc. (null = default)
 *   shopEntry     — how this mount is purchased in the GUI
 *   guiItem       — ItemStack icon shown in the shop (defaults to entity spawn egg)
 */
public class MountDefinition {

    private final String id;
    private final String displayName;
    private final EntityType entityType;
    private final String entityVariant;      // null = default variant
    private final MountStats stats;
    private final MountAbility ability;
    private final Sound ambientSound;
    private final Sound mountSound;
    private final Sound dismountSound;
    private final Particle movementParticle;
    private final ShopEntry shopEntry;
    private final ItemStack guiItem;
    private final String guiIconKey;
    private final boolean hasAbility;

    private MountDefinition(Builder b) {
        this.id               = b.id;
        this.displayName      = b.displayName;
        this.entityType       = b.entityType;
        this.entityVariant    = b.entityVariant;
        this.stats            = b.stats;
        this.ability          = b.ability;
        this.ambientSound     = b.ambientSound;
        this.mountSound       = b.mountSound;
        this.dismountSound    = b.dismountSound;
        this.movementParticle = b.movementParticle;
        this.shopEntry        = b.shopEntry;
        this.guiItem          = b.guiItem != null ? b.guiItem : defaultIcon(b.entityType);
        this.guiIconKey       = b.guiIconKey;
        this.hasAbility       = b.ability != null;
    }

    private static ItemStack defaultIcon(EntityType type) {
        // Try to find a matching spawn egg; fall back to PAPER
        try {
            Material mat = Material.valueOf(type.name() + "_SPAWN_EGG");
            return new ItemStack(mat);
        } catch (IllegalArgumentException e) {
            return new ItemStack(Material.PAPER);
        }
    }

    public String getId()                           { return id; }
    public String getDisplayName()                  { return displayName; }
    public EntityType getEntityType()               { return entityType; }
    public Optional<String> getEntityVariant()      { return Optional.ofNullable(entityVariant); }
    public MountStats getStats()                    { return stats; }
    public Optional<MountAbility> getAbility()      { return Optional.ofNullable(ability); }
    public boolean hasAbility()                     { return hasAbility; }
    public Sound getAmbientSound()                  { return ambientSound; }
    public Sound getMountSound()                    { return mountSound; }
    public Sound getDismountSound()                 { return dismountSound; }
    public Optional<Particle> getMovementParticle() { return Optional.ofNullable(movementParticle); }
    public ShopEntry getShopEntry()                 { return shopEntry; }
    public ItemStack getGuiItem()                   { return guiItem; }
    public Optional<String> getGuiIconKey()         { return Optional.ofNullable(guiIconKey); }

    // -------------------------------------------------------------------------
    public static class Builder {
        private final String id;
        private String displayName;
        private EntityType entityType;
        private String entityVariant    = null;
        private MountStats stats;
        private MountAbility ability    = null;
        private Sound ambientSound      = Sound.ENTITY_CAT_AMBIENT;
        private Sound mountSound        = Sound.ENTITY_HORSE_SADDLE;
        private Sound dismountSound     = Sound.ENTITY_HORSE_LAND;
        private Particle movementParticle = null;
        private ShopEntry shopEntry     = ShopEntry.free();
        private ItemStack guiItem       = null;
        private String guiIconKey       = null;

        public Builder(String id) { this.id = id; }

        public Builder displayName(String v)        { displayName = v;       return this; }
        public Builder entityType(EntityType v)     { entityType = v;        return this; }
        public Builder entityVariant(String v)      { entityVariant = v;     return this; }
        public Builder stats(MountStats v)          { stats = v;             return this; }
        public Builder ability(MountAbility v)      { ability = v;           return this; }
        public Builder ambientSound(Sound v)        { ambientSound = v;      return this; }
        public Builder mountSound(Sound v)          { mountSound = v;        return this; }
        public Builder dismountSound(Sound v)       { dismountSound = v;     return this; }
        public Builder movementParticle(Particle v) { movementParticle = v;  return this; }
        public Builder shopEntry(ShopEntry v)       { shopEntry = v;         return this; }
        public Builder guiItem(ItemStack v)         { guiItem = v;           return this; }
        public Builder guiIconKey(String v)         { guiIconKey = v;        return this; }

        public MountDefinition build() {
            if (id == null || entityType == null || stats == null)
                throw new IllegalStateException("id, entityType, and stats are required");
            if (displayName == null) displayName = id;
            if (shopEntry == null)   shopEntry   = ShopEntry.free();
            return new MountDefinition(this);
        }
    }
}
