package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Lets a {@link io.github.asdru22.fridium.components.ai.ChaseAIComponent} enemy strike the {@link io.github.asdru22.fridium.components.control.PlayerComponent} once it is within {@code reach} tiles. The attack winds up
 * for {@code windup} seconds, playing the attack animation, and only lands if the player is still in reach, so it can
 * be dodged. Then it waits {@code cooldown} seconds. Damage and crits come from the entity's {@link StatsComponent}, the hit
 * kind from its {@link AttackerComponent}. {@link io.github.asdru22.fridium.systems.combat.EnemyAttackSystem} drives it.
 */
public final class EnemyAttackComponent implements Component {
    public final float reach;
    public final float windup;
    public final float cooldown;
    public final float knockback;

    /**
     * Seconds until the next attack may start.
     */
    public float timer;
    /**
     * Seconds left in the current wind-up; negative when not winding up.
     */
    public float windupLeft = -1;

    public EnemyAttackComponent(float reach, float windup, float cooldown, float knockback) {
        this.reach = reach;
        this.windup = windup;
        this.cooldown = cooldown;
        this.knockback = knockback;
    }

    public boolean windingUp() {
        return windupLeft >= 0;
    }
}
