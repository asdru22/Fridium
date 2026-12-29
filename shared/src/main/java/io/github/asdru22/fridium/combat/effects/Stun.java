package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.StunnedComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * A mob with the effect stands where it is and starts nothing, its guard down. It ends with the effect, whatever else
 * happens, so a stunned mob always wakes. Give it only to a mob that is not {@link CommittedComponent committed}, as
 * {@link io.github.asdru22.fridium.combat.Stunning} sees to.
 */
public final class Stun implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        // Whoever stunned it may have held it already, so nothing starts before this does.
        e.getOrAdd(CommittedComponent.class, CommittedComponent::new);
        e.getOrAdd(StunnedComponent.class, StunnedComponent::new);
    }

    @Override
    public void end(World world, Entity e) {
        e.removeComponent(CommittedComponent.class);
        e.removeComponent(StunnedComponent.class);
    }
}
