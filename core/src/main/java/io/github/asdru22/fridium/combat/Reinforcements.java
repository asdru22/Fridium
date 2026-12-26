package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.enemies.EnemyDef;

/**
 * How a mob calls others to its side: data only, given to it by
 * {@link io.github.asdru22.fridium.content.enemies.CallToArms} and run by
 * {@link io.github.asdru22.fridium.systems.ai.ReinforcementSystem}. Those it calls give nothing when they die, keep no door
 * shut, are not saved and die with it.
 *
 * @param who      whom it calls
 * @param most     how many of them may live at once with one hero alive
 * @param perHero  how many more for each other living hero
 * @param first    seconds after it appears before the first call may start
 * @param cooldown seconds after a call before the next may start
 * @param warning  seconds it calls before they come, standing still
 * @param calling  effect it has meanwhile, which tells players by its icon and sound
 */
public record Reinforcements(EnemyDef who, int most, int perHero, float first, float cooldown, float warning,
                             EffectDef calling) {
    public Reinforcements {
        if (most < 1 || perHero < 0) throw new IllegalArgumentException(most + " and " + perHero + " per hero");
    }

    /**
     * How many may live at once with {@code heroes} alive.
     */
    public int most(int heroes) {
        return most + perHero * Math.max(0, heroes - 1);
    }
}
