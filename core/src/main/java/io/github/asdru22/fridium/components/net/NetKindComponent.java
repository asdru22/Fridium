package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Server side: sends the entity to clients, which draw it as {@code kind}. Entities without it stay on the server.
 */
public record NetKindComponent(NetKind kind) implements Component {
}
