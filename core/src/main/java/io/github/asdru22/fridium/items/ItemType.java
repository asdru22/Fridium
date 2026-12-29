package io.github.asdru22.fridium.items;

import java.util.List;

/**
 * What kind of thing an item is: the slots it may be worn in, and, for weapons, what a
 * {@link io.github.asdru22.fridium.progression.HeroClass} checks to allow it.
 */
public enum ItemType {
    SWORD(EquipSlot.WEAPON),
    DAGGERS(EquipSlot.WEAPON),
    SPEAR(EquipSlot.WEAPON),
    STAFF(EquipSlot.WEAPON),
    BOW(EquipSlot.WEAPON),
    HELMET(EquipSlot.HELMET),
    CHESTPLATE(EquipSlot.CHESTPLATE),
    BOOTS(EquipSlot.BOOTS),
    ARTEFACT(EquipSlot.ARTEFACT_1, EquipSlot.ARTEFACT_2);

    /**
     * Every slot it fits, the one it goes to first leading.
     */
    public final List<EquipSlot> slots;

    ItemType(EquipSlot... slots) {
        this.slots = List.of(slots);
    }

    public boolean fits(EquipSlot slot) {
        return slots.contains(slot);
    }

    /**
     * The slot it goes to first, such as when worn straight from the bag.
     */
    public EquipSlot slot() {
        return slots.getFirst();
    }
}
