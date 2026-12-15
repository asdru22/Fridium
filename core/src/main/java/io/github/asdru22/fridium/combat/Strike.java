package io.github.asdru22.fridium.combat;

/**
 * How a creature that fights in melee on its own strikes, enemy or pet: data only, run by
 * {@link io.github.asdru22.fridium.components.combat.StrikeComponent}.
 *
 * @param reach     tiles within which it strikes
 * @param windup    seconds before the strike lands, in which the target may step out of reach
 * @param cooldown  seconds between strikes
 * @param knockback tiles it pushes its target
 */
public record Strike(float reach, float windup, float cooldown, float knockback) {
}
