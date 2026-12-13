package io.github.asdru22.fridium.items;

/**
 * What kind of thing an item is: the slot it is worn in, and what a {@link io.github.asdru22.fridium.net.HeroClass}
 * checks to allow it.
 */
public enum ItemType {
    SWORD("Sword", "SW", EquipSlot.WEAPON),
    SPEAR("Spear", "SP", EquipSlot.WEAPON),
    BOW("Bow", "BW", EquipSlot.WEAPON),
    HELMET("Helmet", "HE", EquipSlot.HELMET),
    CHESTPLATE("Chestplate", "CH", EquipSlot.CHESTPLATE),
    BOOTS("Boots", "BO", EquipSlot.BOOTS),
    AMULET("Amulet", "AM", EquipSlot.AMULET);

    public final String displayName;
    /**
     * Two letters drawn as the item's icon.
     */
    public final String icon;
    public final EquipSlot slot;

    ItemType(String displayName, String icon, EquipSlot slot) {
        this.displayName = displayName;
        this.icon = icon;
        this.slot = slot;
    }
}
