package io.github.asdru22.fridium.components.npc;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side, on a hero whose player has the window of {@code npc} open.
 * {@link io.github.asdru22.fridium.systems.npc.VisitSystem} adds and removes it. Not a
 * {@link io.github.asdru22.fridium.components.control.ControlComponent}: when the hero dies the player must still be told
 * that the window closed.
 */
public record VisitComponent(Entity npc) implements Component {
}
