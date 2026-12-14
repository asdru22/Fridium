package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.items.ItemType;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static io.github.asdru22.fridium.items.ItemType.*;

/**
 * A hero a player can pick to play, sent in {@link Protocol.Join}: which {@link ItemType}s it may equip, and the item
 * ids ({@link io.github.asdru22.fridium.items.Items}) it starts with.
 */
public enum HeroClass {
    WARRIOR(EnumSet.of(SWORD, SPEAR, HELMET, CHESTPLATE, BOOTS, AMULET),
        List.of("dull_sword", "amulet"),
        List.of("spear", "helmet", "chestplate", "boots", "bow")),
    ARCHER(EnumSet.of(BOW, HELMET, CHESTPLATE, BOOTS, AMULET),
        List.of("bow"),
        List.of("helmet", "chestplate", "boots", "amulet", "dull_sword"));

    private final Set<ItemType> usable;
    /**
     * Starting items: worn in their slots, and carried in the bag in order.
     */
    public final List<String> equipped, bag;

    HeroClass(Set<ItemType> usable, List<String> equipped, List<String> bag) {
        this.usable = usable;
        this.equipped = equipped;
        this.bag = bag;
    }

    /**
     * Whether this hero may equip items of {@code type}. Any item can still be carried in the bag.
     */
    public boolean canUse(ItemType type) {
        return usable.contains(type);
    }
}
