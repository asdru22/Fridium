package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.combat.strikes.MeleeBlow;

/**
 * How a creature that fights on its own strikes, enemy or pet: data only, run by
 * {@link io.github.asdru22.fridium.components.combat.StrikeComponent}.
 *
 * @param reach     tiles within which it strikes
 * @param windup    seconds before the strike lands, in which the target may step out of reach
 * @param cooldown  seconds between strikes
 * @param knockback tiles it pushes its target
 * @param blow      what happens when it lands
 */
public record Strike(float reach, float windup, float cooldown, float knockback, StrikeBlow blow) {
    /**
     * A melee strike.
     */
    public Strike(float reach, float windup, float cooldown, float knockback) {
        this(reach, windup, cooldown, knockback, new MeleeBlow());
    }
}
