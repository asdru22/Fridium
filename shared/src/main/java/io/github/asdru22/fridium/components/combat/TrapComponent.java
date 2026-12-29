package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: a trap around the entity's {@link io.github.asdru22.fridium.components.physics.TransformComponent} that
 * stuns the first foe of {@code owner} that steps on it, and is gone.
 * {@link io.github.asdru22.fridium.systems.combat.TrapSystem} runs it; how it looks and when it ends without catching
 * anyone is up to the {@link io.github.asdru22.fridium.combat.spawn.AreaFlash} it is on.
 *
 * @param owner   who left it: it goes when its owner leaves, and stays when it dies
 * @param radius  tiles from its middle at which a foe steps on it
 * @param stun    an effect with the {@link io.github.asdru22.fridium.combat.effects.Stun} rule
 * @param seconds how long the foe is stunned
 */
public record TrapComponent(Entity owner, float radius, EffectDef stun, float seconds) implements Component {
}
