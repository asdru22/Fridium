package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on loot rolled for one player: that player's id in the game ({@link io.github.asdru22.fridium.net.PlayerIds}),
 * never its connection, so the loot stays its own when it comes back on a new connection or the game is reloaded. Its
 * {@link VisibilityComponent} says the same for sending and taking.
 */
public record OwnerComponent(String playerId) implements Component {
}
