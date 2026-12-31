package io.github.asdru22.fridium.combat;

/**
 * How a creature that fights on its own strikes, enemy or pet: data only, run by
 * {@link io.github.asdru22.fridium.components.combat.StrikeComponent}.
 *
 * @param reach     tiles from its middle to its target's body within which it strikes
 * @param windup    seconds before the strike lands, in which the target may step out of reach
 * @param cooldown  seconds between strikes
 * @param knockback tiles it pushes its target
 * @param blow      what happens when it lands: {@code MeleeBlow} for a plain melee strike
 */
public record Strike(float reach, float windup, float cooldown, float knockback, StrikeBlow blow) {
}
