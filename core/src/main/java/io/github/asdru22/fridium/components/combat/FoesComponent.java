package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: lets what a hero wears ask who is near it, though a {@link io.github.asdru22.fridium.combat.Perk} is given
 * no world.
 *
 * @param targets everyone alive as {@link io.github.asdru22.fridium.systems.combat.FoesSystem} last collected them, shared by
 *                all heroes
 */
public record FoesComponent(Targeting targets) implements Component {
}
