package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a mob whose temper hangs on the pillars of its level ({@link io.github.asdru22.fridium.level.Pillars}): it
 * has {@code standing} while any stands and {@code fallen} once none does, also on a level that never had one.
 * {@link io.github.asdru22.fridium.systems.combat.PillarBoundSystem} works it out anew every tick.
 */
public record PillarBoundComponent(EffectDef standing, EffectDef fallen) implements Component {
}
