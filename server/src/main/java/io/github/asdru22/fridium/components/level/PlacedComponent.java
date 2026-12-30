package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a mob, item or prop the level itself placed: what its map says there, so what happens to it can be
 * remembered for that. Loot, dropped items, pets and totems are placed by no map and have none.
 */
public record PlacedComponent(Placed as) implements Component {
}
