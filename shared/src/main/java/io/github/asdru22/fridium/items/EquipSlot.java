package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.progression.LevelRewards.Reward;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * Where a hero wears an item. Each slot holds one item, whose {@link ItemType} must {@link ItemType#fits fit} it. A
 * slot may open only at some level ({@link #unlock}).
 */
public enum EquipSlot {
    /**
     * Each hero has its own silhouette here, {@link io.github.asdru22.fridium.content.heroes.HeroDef#emptySlot}, so this one is
     * only the placeholder.
     */
    WEAPON(Sprites.MISSING_ITEM, null),
    HELMET(Sprites.INVENTORY_SLOT_HELMET, null),
    CHESTPLATE(Sprites.INVENTORY_SLOT_CHESTPLATE, null),
    BOOTS(Sprites.INVENTORY_SLOT_BOOTS, null),
    ARTEFACT_1(Sprites.INVENTORY_SLOT_ARTEFACT, null),
    ARTEFACT_2(Sprites.INVENTORY_SLOT_ARTEFACT, Reward.ARTEFACT_SLOT_2);

    /**
     * The artefact slots, in order: slot {@code n} is at index {@code n - 1}, used with the matching
     * {@code client/Action.ARTEFACTS} key.
     */
    public static final List<EquipSlot> ARTEFACTS = List.of(ARTEFACT_1, ARTEFACT_2);

    /**
     * Silhouette the inventory screen draws while the slot is empty. A name only: the server holds no textures.
     */
    public final SpriteRef empty;
    /**
     * The level reward that opens it, or null for a slot every hero has.
     */
    public final Reward unlock;

    EquipSlot(SpriteRef empty, Reward unlock) {
        this.empty = empty;
        this.unlock = unlock;
    }

    /**
     * Whether a hero at {@code level} may wear something here.
     */
    public boolean open(int level) {
        return LevelRewards.reached(unlock, level);
    }

    /**
     * Its number among {@link #ARTEFACTS}, from 1; 0 for any other slot.
     */
    public int artefactSlot() {
        return ARTEFACTS.indexOf(this) + 1;
    }
}
