package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: how a mob was made for the depth and the party it fights, so those it calls are made alike.
 *
 * @param abilities whether mobs use the abilities they only have against two or more players
 */
public record GrownComponent(MobGrowth growth, boolean abilities) implements Component {
}
