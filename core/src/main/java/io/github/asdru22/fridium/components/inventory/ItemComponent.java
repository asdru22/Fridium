package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on an item lying in the world: what it is, and when a hero may pick it up.
 */
public final class ItemComponent implements Component {
    public final ItemDef def;
    /**
     * Seconds until it can be picked up, so a dropped item is not grabbed back at once.
     */
    public float delay;
    /**
     * Set by the hero that picked it up. Despawning waits until the system ends, so without it a second hero in range
     * would take the same item in the same tick.
     */
    public boolean taken;

    public ItemComponent(ItemDef def, float delay) {
        this.def = def;
        this.delay = delay;
    }
}
