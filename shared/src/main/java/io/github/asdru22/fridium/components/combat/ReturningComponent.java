package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: this projectile flies to {@code to}, wherever that walks, and is gone once it is there.
 * {@link io.github.asdru22.fridium.systems.combat.ReturningArrowSystem} points it.
 *
 * @param speed tiles per second
 */
public record ReturningComponent(Entity to, float speed) implements Component {
}
