package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the replica of a thing lying or standing in the world that the cursor can pick: an item, a coin pile,
 * or a prop such as a door, a chest or a grave. {@link io.github.asdru22.fridium.systems.render.hud.PropHoverSystem}
 * picks the frontmost one under the cursor; a click or the interact key acts on it if it has a reach. Its name, if it
 * has one, comes from an {@link ItemLabelComponent} beside it.
 *
 * @param reach tiles from the hero's feet within which a click works; 0 for a thing no click acts on, such as coins
 */
public record HoverTargetComponent(float reach) implements Component {
}
