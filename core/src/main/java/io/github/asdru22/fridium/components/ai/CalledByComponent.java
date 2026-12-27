package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, beside a {@link FollowOwnerComponent}: an artefact called this pet, which lives only while its owner
 * wears that artefact: see {@link io.github.asdru22.fridium.systems.ai.CalledPetSystem}.
 *
 * @param artefact the artefact's {@link io.github.asdru22.fridium.combat.Cooldowns} id
 */
public record CalledByComponent(String artefact) implements Component {
}
