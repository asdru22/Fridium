package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.physics.Reach;

/**
 * Client side, on the replica of an item lying in the world or a prop such as a chest: the name
 * {@link io.github.asdru22.fridium.systems.render.ItemHoverSystem} shows while the cursor is over it, and what a click
 * or the interact key acts on, if it has a reach.
 *
 * @param name   shown above it
 * @param rarity colours the name; null for white, such as a chest
 * @param reach  how close the hero must be for a click to work; null for a thing no click acts on, such as coins
 */
public record ItemLabelComponent(String name, Rarity rarity, Reach.Range reach) implements Component {
    public ItemLabelComponent(String name, Reach.Range reach) {
        this(name, null, reach);
    }
}
