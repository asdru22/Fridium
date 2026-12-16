package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Shoots an arrow on left click toward the entity's {@link io.github.asdru22.fridium.components.control.AimComponent}, at most as often as its
 * {@link io.github.asdru22.fridium.stats.Stat#ATTACK_SPEED} allows. The
 * arrow flies at {@code speed} tiles per second; how far it flies, its knockback and its damage come from the entity's
 * {@link StatsComponent}, and the hit kind from its {@link AttackerComponent}.
 */
public final class RangedAttackComponent implements ControlComponent {
    public final float speed;
    /**
     * The cooldown and the click waiting for it.
     */
    public final AttackClock clock = new AttackClock();

    public RangedAttackComponent(float speed) {
        this.speed = speed;
    }
}
