package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the replica of an item lying in the world or a prop such as a chest: the name
 * {@link io.github.asdru22.fridium.systems.render.ItemHoverSystem} shows while the cursor is over it, and what a click
 * or the interact key acts on.
 *
 * @param name shown above it
 */
public record ItemLabelComponent(String name) implements Component {
}
