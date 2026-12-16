package io.github.asdru22.fridium.items;

/**
 * What kind of thing an item is: the slot it is worn in, and, for weapons, what a
 * {@link io.github.asdru22.fridium.net.HeroClass} checks to allow it.
 */
public enum ItemType {
    SWORD(EquipSlot.WEAPON),
    SPEAR(EquipSlot.WEAPON),
    BOW(EquipSlot.WEAPON),
    HELMET(EquipSlot.HELMET),
    CHESTPLATE(EquipSlot.CHESTPLATE),
    BOOTS(EquipSlot.BOOTS),
    ARTEFACT(EquipSlot.ARTEFACT);

    public final EquipSlot slot;

    ItemType(EquipSlot slot) {
        this.slot = slot;
    }
}
