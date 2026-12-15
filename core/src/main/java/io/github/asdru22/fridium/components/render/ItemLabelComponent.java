package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the replica of an item lying in the world: the name {@link io.github.asdru22.fridium.systems.render.ItemHoverSystem}
 * shows while the cursor is over it, and the item a click picks up.
 *
 * @param name shown above the item
 */
public record ItemLabelComponent(String name) implements Component {
}
