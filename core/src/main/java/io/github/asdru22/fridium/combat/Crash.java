package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.level.Pillars;

/**
 * A rush that ends in a pillar brings it down and leaves the rusher with {@code stun} for {@code seconds}. One that ends
 * at a wall, or where a pillar stood until another hit it this tick, does nothing more.
 *
 * @param stun an effect with the {@link io.github.asdru22.fridium.combat.effects.Stun} rule
 */
public record Crash(EffectDef stun, float seconds) implements RushEnd {
    @Override
    public void ended(Stop stop) {
        var at = stop.ranInto();
        if (at == null || !Pillars.stands(stop.level(), at.x, at.y)) return;
        if (!stop.changer().change(stop.world(), Pillars.fall(stop.level(), at.x, at.y))) return;
        var effects = stop.mob().getComponent(EffectsComponent.class);
        var stats = stop.mob().getComponent(StatsComponent.class);
        if (effects.isEmpty() || stats.isEmpty()) return;
        effects.get().apply(stats.get(), stun, seconds);
        // The effect's rule runs next tick: until then nothing else may start.
        stop.mob().addComponent(CommittedComponent.class, new CommittedComponent());
    }
}
