package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;

/**
 * An equippable a player can carry in their inventory. Items hold no state of their own, so one instance per id lives
 * in {@link Items} and both server and clients look items up there by {@link #id}, the only thing sent over the network.
 */
public interface Item extends Equippable {
    /**
     * Unique key in {@link Items}.
     */
    String id();

    /**
     * Name shown in the tooltip.
     */
    String name();

    ItemType type();

    /**
     * Tags this item's stat modifiers with its {@link #id}, so they are removed together on unequip.
     */
    @Override
    default Source source() {
        return new Source.Item(id());
    }
}
