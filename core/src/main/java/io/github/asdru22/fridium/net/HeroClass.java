package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;

import java.util.EnumSet;
import java.util.Set;

import static io.github.asdru22.fridium.items.ItemType.*;

/**
 * A hero a player can pick to play, sent in {@link Protocol.Join}. Armor and amulets suit every hero; only the kinds of
 * weapon ({@link ItemType}) differ, whatever the concrete item is.
 */
public enum HeroClass {
    WARRIOR(EnumSet.of(SWORD, SPEAR)),
    ARCHER(EnumSet.of(BOW));

    private final Set<ItemType> weapons;

    HeroClass(Set<ItemType> weapons) {
        this.weapons = weapons;
    }

    /**
     * Whether this hero may equip items of {@code type}. Any item can still be carried in the bag.
     */
    public boolean canUse(ItemType type) {
        return type.slot != EquipSlot.WEAPON || weapons.contains(type);
    }
}
