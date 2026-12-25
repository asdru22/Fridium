package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a hero: the id ({@link io.github.asdru22.fridium.net.Connections}) of the client playing it,
 * for messages meant only for them.
 */
public record ClientConnectionComponent(int connectionId) implements Component {
}
