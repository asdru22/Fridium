package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.render.MapMark;

/**
 * Client side: the dot that shows the entity on the minimap; an entity without one is not on it.
 */
public record MapMarkComponent(MapMark mark) implements Component {
}
