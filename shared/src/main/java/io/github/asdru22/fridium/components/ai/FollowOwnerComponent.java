package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: makes the entity a pet of {@code owner}. With nothing to chase,
 * {@link io.github.asdru22.fridium.systems.ai.ChaseSystem} walks it after its owner; past {@code leash} tiles from the
 * owner {@link io.github.asdru22.fridium.systems.ai.LeashSystem} brings it back to the owner's side, and it dies with
 * its owner.
 *
 * @param owner who summoned it
 * @param def   what it is, so a new summon of the same kind replaces it
 * @param leash tiles from the owner it may stray
 */
public record FollowOwnerComponent(Entity owner, PetDef def, float leash) implements Component {
}
