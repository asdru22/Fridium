package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * After {@code seconds} without attacking, the next attack of its holder's weapon does {@code percent} percent more damage:
 * all of it, each strike and each foe hit, and it is used up even if it hits nobody. Abilities and artefacts are no attacks.
 * The wait is the hero's own {@link AttackClock#idle}, counted whatever it wears, so putting this on again does not
 * shorten it; a new body, as after a door, waits anew.
 */
public record Patience(double percent, float seconds) implements Perk {
    /**
     * Seconds the effect showing it lasts unless renewed, as it is each tick.
     */
    private static final float SHOWN = 0.25f;
    /**
     * Less than a tick, for a wait added up out of ticks.
     */
    private static final float ROUNDING = 1e-3f;
    private static final SavedUp READY = new SavedUp(Effects.STEADY_AIM);

    @Override
    public void tick(Entity self) {
        if (idle(self) + ROUNDING >= seconds) READY.set(self, 1, SHOWN);
        else READY.clear(self);
    }

    private static float idle(Entity self) {
        return self.getComponent(MeleeAttackComponent.class).map(melee -> melee.clock)
            .or(() -> self.getComponent(RangedAttackComponent.class).map(ranged -> ranged.clock))
            .map(clock -> clock.idle).orElse(0f);
    }

    @Override
    public AttackBoost attacking(Entity self, AttackBoost boost) {
        if (READY.of(self) <= 0) return boost;
        READY.clear(self);
        return boost.times(1 + percent / 100);
    }

    @Override
    public void takenOff(Entity self) {
        READY.clear(self);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("more", percent, "seconds", (double) seconds);
    }
}
