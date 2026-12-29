package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: the one way to stun a mob, so nothing that holds it already is broken off halfway.
 */
public final class Stunning {
    private Stunning() {
    }

    /**
     * Gives {@code mob} the effect {@code stun} for {@code seconds}, or leaves it stunned if it already is for longer.
     * Not one in the middle of something, such as a rush ({@link CommittedComponent}), nor one without effects, such as a
     * totem.
     *
     * @param stun an effect with the {@link io.github.asdru22.fridium.combat.effects.Stun} rule
     * @return whether it is stunned now
     */
    public static boolean stun(Entity mob, EffectDef stun, float seconds) {
        var effects = mob.getComponent(EffectsComponent.class).orElse(null);
        var stats = mob.getComponent(StatsComponent.class).orElse(null);
        if (effects == null || stats == null) return false;
        if (mob.hasComponent(CommittedComponent.class) && !effects.has(stun)) return false;
        if (effects.left(stun) < seconds) effects.apply(stats, stun, seconds);
        // The effect's rule runs next tick: until then nothing else may start.
        mob.getOrAdd(CommittedComponent.class, CommittedComponent::new);
        return true;
    }
}
