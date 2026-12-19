package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Foes stop seeing whoever has the effect: it gets a {@link HiddenComponent}, which
 * {@link io.github.asdru22.fridium.ai.Targeting} leaves out, and every mob angry with it calms down, a taunted one
 * included. Mobs that only saw it nearby lose it on their own. Its {@link AggroComponent#left} runs out here, so
 * {@link io.github.asdru22.fridium.systems.ai.AggroSystem} does the calming, taunt icon and all.
 */
public final class Hide implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.addComponent(HiddenComponent.class, new HiddenComponent());
        world.each(AggroComponent.class, aggro -> {
            if (aggro.target == e) aggro.left = 0;
        });
    }

    @Override
    public void end(World world, Entity e) {
        e.removeComponent(HiddenComponent.class);
    }
}
