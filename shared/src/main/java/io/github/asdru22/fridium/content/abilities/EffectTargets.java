package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Who an {@link EffectAbility} gives its effect to. As {@link DescriptionArgs}, it gives the numbers the ability's
 * description names about them (none unless it overrides {@link #args}).
 */
public interface EffectTargets extends DescriptionArgs {
    /**
     * Calls {@code visit} with every entity that gets the effect when {@code caster} casts. Called outside
     * {@link World} iteration.
     */
    void each(World world, Entity caster, Consumer<Entity> visit);

    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * Only the caster.
     */
    record Self() implements EffectTargets {
        @Override
        public void each(World world, Entity caster, Consumer<Entity> visit) {
            visit.accept(caster);
        }
    }

    /**
     * Every living entity on the caster's team within {@code reach} of it, the caster included, hidden ones too.
     * Nobody if the caster has no team or no position. Its description names the {@code radius}.
     */
    record AlliesWithin(ReachShape reach) implements EffectTargets {
        @Override
        public void each(World world, Entity caster, Consumer<Entity> visit) {
            caster.getComponent(TransformComponent.class).ifPresent(t -> {
                var targets = new Targeting();
                targets.refresh(world);
                targets.eachAlly(caster, HitboxComponent.middle(caster, t.pos), reach, visit);
            });
        }

        @Override
        public Map<String, Double> args(StatsComponent stats) {
            return Map.of("radius", (double) reach.width());
        }
    }
}
