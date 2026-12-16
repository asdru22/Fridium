package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Where a hero wears an item. Each slot holds one item, whose {@link ItemType#slot} must match.
 */
public enum EquipSlot {
    /**
     * Each hero has its own silhouette here, {@link io.github.asdru22.fridium.content.heroes.HeroDef#emptySlot}, so this one is
     * only the placeholder.
     */
    WEAPON(Sprites.MISSING_ITEM),
    HELMET(Sprites.INVENTORY_SLOT_HELMET),
    CHESTPLATE(Sprites.INVENTORY_SLOT_CHESTPLATE),
    BOOTS(Sprites.INVENTORY_SLOT_BOOTS),
    ARTEFACT(Sprites.INVENTORY_SLOT_ARTEFACT);

    /**
     * Silhouette the inventory screen draws while the slot is empty. A name only: the server holds no textures.
     */
    public final SpriteRef empty;

    EquipSlot(SpriteRef empty) {
        this.empty = empty;
    }
}
