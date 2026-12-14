package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.EnumSet;
import java.util.Set;

import static io.github.asdru22.fridium.items.ItemType.*;

/**
 * A hero a player can pick to play, sent in {@link Protocol.Join}. Armor and amulets suit every hero; only the kinds of
 * weapon ({@link ItemType}) differ, whatever the concrete item is.
 */
public enum HeroClass {
    WARRIOR(EnumSet.of(SWORD, SPEAR), Sprites.INVENTORY_WEAPON_WARRIOR),
    ARCHER(EnumSet.of(BOW), Sprites.INVENTORY_WEAPON_ARCHER);

    private final Set<ItemType> weapons;
    private final SpriteRef weaponSlot;

    HeroClass(Set<ItemType> weapons, SpriteRef weaponSlot) {
        this.weapons = weapons;
        this.weaponSlot = weaponSlot;
    }

    /**
     * The silhouette this hero's inventory shows in its empty {@code slot}: shared for armor, its own for the weapon.
     */
    public SpriteRef emptySlot(EquipSlot slot) {
        return slot == EquipSlot.WEAPON ? weaponSlot : slot.empty;
    }

    /**
     * Whether this hero may equip items of {@code type}. Any item can still be carried in the bag.
     */
    public boolean canUse(ItemType type) {
        return type.slot != EquipSlot.WEAPON || weapons.contains(type);
    }
}
