package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Something a perk has ready for a later hit, kept as a timed effect: so its hero sees its icon, it runs out, and it goes
 * through doors and saves but not through death, all like any effect. Its power is how much there is.
 */
record SavedUp(EffectDef effect) {
    /**
     * How much {@code self} has ready, 0 for nothing.
     */
    float of(Entity self) {
        return self.getComponent(EffectsComponent.class).map(effects -> effects.power(effect)).orElse(0f);
    }

    /**
     * {@code self} has {@code amount}, over 0, ready for {@code seconds} from now, or what it had if that is more.
     */
    void set(Entity self, float amount, float seconds) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.apply(stats, effect, seconds, amount)));
    }

    /**
     * {@code self} used it, or lost it.
     */
    void clear(Entity self) {
        self.getComponent(EffectsComponent.class).ifPresent(effects -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.end(stats, effect)));
    }
}
