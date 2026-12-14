package io.github.asdru22.fridium.items;

/**
 * What kind of thing an item is: the slot it is worn in, and, for weapons, what a
 * {@link io.github.asdru22.fridium.net.HeroClass} checks to allow it.
 */
public enum ItemType {
    SWORD("Sword", EquipSlot.WEAPON),
    SPEAR("Spear", EquipSlot.WEAPON),
    BOW("Bow", EquipSlot.WEAPON),
    HELMET("Helmet", EquipSlot.HELMET),
    CHESTPLATE("Chestplate", EquipSlot.CHESTPLATE),
    BOOTS("Boots", EquipSlot.BOOTS),
    ARTEFACT("Artefact", EquipSlot.ARTEFACT);

    public final String displayName;
    public final EquipSlot slot;

    ItemType(String displayName, EquipSlot slot) {
        this.displayName = displayName;
        this.slot = slot;
    }
}
