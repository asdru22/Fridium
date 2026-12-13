package io.github.asdru22.fridium.items;

/**
 * Where a hero wears an item. Each slot holds one item, whose {@link ItemType#slot} must match.
 */
public enum EquipSlot {
    WEAPON("WPN"),
    HELMET("HLM"),
    CHESTPLATE("CHS"),
    BOOTS("BTS"),
    AMULET("AMU");

    /**
     * Short label drawn in the empty slot.
     */
    public final String label;

    EquipSlot(String label) {
        this.label = label;
    }
}
