package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Foes stop seeing whoever has the effect: it gets a {@link HiddenComponent}, which
 * {@link io.github.asdru22.fridium.ai.Targeting} leaves out, and every mob angry with it calms down, a taunted one
 * included, each time it is given on purpose. Hiding by a dodge ({@link HiddenComponent#dodged}) leaves taunted ones
 * angry. Mobs that only saw it nearby lose it on their own. Its {@link AggroComponent#left} runs out here, so
 * {@link io.github.asdru22.fridium.systems.ai.AggroSystem} does the calming, taunt icon and all.
 */
public final class Hide implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        if (!e.getOrAdd(HiddenComponent.class, HiddenComponent::new).dodged) calm(world, e, true);
    }

    @Override
    public void renew(World world, Entity e) {
        calm(world, e, true);
    }

    @Override
    public void tick(World world, Entity e, float delta) {
        e.getComponent(HiddenComponent.class).filter(hidden -> hidden.dodged).ifPresent(hidden -> {
            hidden.dodged = false;
            calm(world, e, false);
        });
    }

    @Override
    public void end(World world, Entity e) {
        e.removeComponent(HiddenComponent.class);
    }

    private static void calm(World world, Entity e, boolean taunted) {
        world.each(AggroComponent.class, aggro -> {
            if (aggro.target == e && (taunted || !aggro.taunted)) aggro.left = 0;
        });
    }
}
