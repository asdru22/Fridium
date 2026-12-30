package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;

/**
 * A rush that ends in a block that breaks from it, as a pillar does, leaves the rusher with {@code stun} for
 * {@code seconds}. One that ends at a wall, or where a pillar stood until another hit it this tick, does nothing more.
 *
 * @param stun an effect with the {@link io.github.asdru22.fridium.combat.effects.Stun} rule
 */
public record Crash(EffectDef stun, float seconds) implements RushEnd {
    @Override
    public void ended(Stop stop) {
        if (stop.ranInto() == null || !stop.hits().charge(stop.world(), stop.mob(), stop.ranInto())) return;
        Stunning.stun(stop.mob(), stun, seconds);
    }
}
