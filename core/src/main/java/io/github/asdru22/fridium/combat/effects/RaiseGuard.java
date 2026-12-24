package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.perks.FrontBlock;
import io.github.asdru22.fridium.components.combat.GuardComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;
import java.util.Map;

/**
 * Whoever has the effect holds a shield up toward its aim: it faces there however it walks ({@link FaceAimComponent})
 * and blocks the hits coming from {@code arc} degrees around it ({@link FrontBlock}), more with
 * {@link Stat#BRACE_POWER}. Clients draw a wall there ({@link GuardComponent}).
 */
public record RaiseGuard(double arc) implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        double wide = e.getComponent(StatsComponent.class).map(this::arc).orElse(arc);
        e.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(RaiseGuard.class, new FrontBlock(wide));
        e.addComponent(FaceAimComponent.class, new FaceAimComponent());
        e.addComponent(GuardComponent.class, new GuardComponent((float) wide));
    }

    @Override
    public void end(World world, Entity e) {
        e.getComponent(PerksComponent.class).ifPresent(perks -> perks.remove(RaiseGuard.class));
        e.removeComponent(FaceAimComponent.class);
        e.removeComponent(GuardComponent.class);
    }

    private double arc(StatsComponent stats) {
        return Math.min(360, arc * stats.power(Stat.BRACE_POWER));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("arc", arc(stats));
    }
}
