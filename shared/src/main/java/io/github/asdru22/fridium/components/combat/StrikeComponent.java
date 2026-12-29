package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.combat.StrikeBlow;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Lets a creature that fights on its own, an enemy or a pet, strike its nearest foe of another team once it is within
 * {@link Strike#reach} tiles. The attack winds up for {@link Strike#windup} seconds, playing the attack animation, and
 * only lands if the foe is still in reach, so it can be dodged; a shot is let go anyway
 * ({@link StrikeBlow#landsAtOnce}). Then it waits {@link Strike#cooldown} seconds. Damage
 * and crits come from the entity's {@link StatsComponent}, the hit kind from its {@link AttackerComponent}.
 * {@link io.github.asdru22.fridium.systems.combat.StrikeSystem} drives it.
 */
public final class StrikeComponent implements Component {
    public final float reach;
    public final float windup;
    public final float cooldown;
    public final float knockback;
    public final StrikeBlow blow;

    /**
     * Seconds until the next attack may start.
     */
    public float timer;
    /**
     * Seconds left in the current wind-up; negative when not winding up.
     */
    public float windupLeft = -1;
    /**
     * The foe the current wind-up is against; means nothing when not winding up.
     */
    public Entity target;

    public StrikeComponent(Strike strike) {
        this.reach = strike.reach();
        this.windup = strike.windup();
        this.cooldown = strike.cooldown();
        this.knockback = strike.knockback();
        this.blow = strike.blow();
    }

    public boolean windingUp() {
        return windupLeft >= 0;
    }
}
