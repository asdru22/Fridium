package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.Rarity;

/**
 * Client side, on the replica of an item lying in the world: a vertical light beam over it, coloured and sized by
 * {@code rarity}. Drawn by {@link io.github.asdru22.fridium.systems.render.LootBeamSystem}.
 */
public record LightBeamComponent(Rarity rarity) implements Component {
}
