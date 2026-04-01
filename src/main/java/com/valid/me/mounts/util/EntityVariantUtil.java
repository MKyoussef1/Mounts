package com.valid.me.mounts.util;

import org.bukkit.entity.*;

/**
 * Applies entity variants after spawning.
 *
 * Supported entity+variant pairs (add more as needed):
 *   FOX    → Fox.Type      (RED, ARCTIC)
 *   FROG   → Frog.Variant  (TEMPERATE, WARM, COLD)
 *   CAT    → Cat.Type      (TABBY, BLACK, RED, SIAMESE, BRITISH_SHORTHAIR, CALICO, PERSIAN, RAGDOLL, WHITE, JELLIE, ALL_BLACK)
 *   PARROT → Parrot.Variant (RED, BLUE, GREEN, CYAN, GRAY)
 *   WOLF   → Wolf.Variant  (PALE, SPOTTED, SNOWY, BLACK, ASHEN, RUSTY, WOODS, CHESTNUT, STRIPED)
 *   RABBIT → Rabbit.Type   (BROWN, WHITE, BLACK, BLACK_AND_WHITE, GOLD, SALT_AND_PEPPER, THE_KILLER_BUNNY)
 *   MUSHROOM_COW → MushroomCow.Variant (RED, BROWN)
 *   HORSE  → Horse.Color + Horse.Style
 *   LLAMA  → Llama.Color
 *
 * Usage in MountDefinition.Builder:
 *   .entityVariant("ARCTIC")   // string matched case-insensitively
 *
 * Unrecognised variant strings are silently ignored.
 */
public class EntityVariantUtil {

    private static final Wolf.Variant[] WolfVariants = new Wolf.Variant[] {
            Wolf.Variant.ASHEN,
            Wolf.Variant.PALE,
            Wolf.Variant.SNOWY,
            Wolf.Variant.SPOTTED,
            Wolf.Variant.STRIPED,
            Wolf.Variant.BLACK,
            Wolf.Variant.CHESTNUT,
            Wolf.Variant.WOODS,
            Wolf.Variant.RUSTY
    };

    /**
     * Apply `variantName` to `entity`.
     * No-op if the entity type doesn't support variants or name is null/blank.
     */
    public static void apply(Entity entity, String variantName) {
        if (variantName == null || variantName.isBlank()) return;
        String v = variantName.toUpperCase();

        if (entity instanceof Fox fox) {
            try { fox.setFoxType(Fox.Type.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Frog frog) {
            try { frog.setVariant(Frog.Variant.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Cat cat) {
            try { cat.setCatType(Cat.Type.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Parrot parrot) {
            try { parrot.setVariant(Parrot.Variant.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Wolf wolf) {
            // Wolf.Variant is a Keyed — match by name
            for (Wolf.Variant wv : WolfVariants) {
                if (wv.getKey().getKey().equalsIgnoreCase(variantName)) {
                    wolf.setVariant(wv);
                    break;
                }
            }
        } else if (entity instanceof Rabbit rabbit) {
            try { rabbit.setRabbitType(Rabbit.Type.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof MushroomCow cow) {
            try { cow.setVariant(MushroomCow.Variant.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Horse horse) {
            // Expected format: "BLACK_DOTS" → try as Horse.Color first, then Horse.Style
            try { horse.setColor(Horse.Color.valueOf(v)); } catch (IllegalArgumentException ignored) {}
            try { horse.setStyle(Horse.Style.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        } else if (entity instanceof Llama llama) {
            try { llama.setColor(Llama.Color.valueOf(v)); } catch (IllegalArgumentException ignored) {}
        }
        // Ocelot, Axolotl, Goat etc can be added similarly
    }
}
