package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.combat.SlowedComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Time passes at {@code pace} times its speed for whoever has the effect: see
 * {@link io.github.asdru22.fridium.combat.Pace}. For mobs: heroes move and attack by stats.
 */
public record SlowTime(float pace) implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.addComponent(SlowedComponent.class, new SlowedComponent(pace));
    }

    @Override
    public void end(World world, Entity e) {
        e.removeComponent(SlowedComponent.class);
    }

    /**
     * {@code slow}: percent of its speed it loses.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("slow", 100 * (1 - (double) pace));
    }
}
