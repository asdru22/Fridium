package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: a mob {@code by} called to its side, which dies when {@code by} does.
 */
public record CalledComponent(Entity by) implements Component {
}
