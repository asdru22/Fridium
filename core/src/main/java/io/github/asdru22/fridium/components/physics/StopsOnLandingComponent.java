package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Marks something thrown, such as an item, that stops where it lands instead of sliding on along the ground.
 */
public record StopsOnLandingComponent() implements Component {
}
