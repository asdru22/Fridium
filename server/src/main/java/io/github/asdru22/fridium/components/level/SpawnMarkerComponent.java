package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a mob, item or chest the level itself placed: the marker it came from, so what happens to it can be
 * remembered for that marker. Loot, dropped items, pets and totems come from no marker and have none.
 */
public record SpawnMarkerComponent(Marker marker) implements Component {
}
