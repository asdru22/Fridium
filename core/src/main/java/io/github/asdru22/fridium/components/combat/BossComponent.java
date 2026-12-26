package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * On a boss, on both sides: which enemy it is, by its id, so clients name it over its health bar at the top of the
 * window. {@code net.sync.BossField} brings it to clients.
 */
public record BossComponent(String id) implements Component {
}
