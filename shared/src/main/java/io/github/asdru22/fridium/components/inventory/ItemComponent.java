package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on an item lying in the world: what it is, enchantments included, so they survive a drop, and when a hero may pick it up.
 */
public final class ItemComponent implements Component {
    public final ItemInstance item;
    /**
     * Seconds until it can be picked up, so a dropped item is not grabbed back at once.
     */
    public float delay;
    /**
     * Set by the hero that picked it up. Despawning waits until the system ends, so without it a second hero in range
     * would take the same item in the same tick.
     */
    public boolean taken;

    public ItemComponent(ItemInstance item, float delay) {
        this.item = item;
        this.delay = delay;
    }
}
