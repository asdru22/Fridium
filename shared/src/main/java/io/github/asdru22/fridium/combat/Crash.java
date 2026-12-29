package io.github.asdru22.fridium.combat;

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
        Stunning.stun(stop.mob(), stun, seconds);
    }
}
