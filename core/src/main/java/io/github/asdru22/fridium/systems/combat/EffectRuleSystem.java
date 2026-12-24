package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: calls the {@link io.github.asdru22.fridium.combat.EffectRule}s of every effect that started or ended
 * since the last tick ({@link EffectsComponent#drainChanges}), in the order it happened, then those of every effect
 * still running. Add it before the AI, so an effect given last tick counts for whom mobs see this one.
 */
public final class EffectRuleSystem implements GameSystem {
    /**
     * The hooks to call this tick, collected before any is called: one may spawn entities or change effects, which the
     * world and the effects do not allow while they are iterated.
     */
    private final List<Runnable> changes = new ArrayList<>(), ticks = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(EffectsComponent.class, (e, fx) -> {
            fx.drainChanges((def, phase) -> {
                for (var rule : def.rules()) changes.add(() -> phase.fire(rule, world, e));
            });
            if (TimeStop.stopped(e)) return;
            for (var a : fx.active())
                for (var rule : a.def.rules()) ticks.add(() -> rule.tick(world, e, delta));
        });
        changes.forEach(Runnable::run);
        ticks.forEach(Runnable::run);
        changes.clear();
        ticks.clear();
    }
}
