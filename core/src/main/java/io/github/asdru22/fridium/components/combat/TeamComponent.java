package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: the side the entity fights on. Hits skip its allies, and its AI only goes after other teams. Whatever an
 * entity brings into the world to fight for it, such as a pet or a totem, gets the same team.
 */
public record TeamComponent(Team team) implements Component {
}
