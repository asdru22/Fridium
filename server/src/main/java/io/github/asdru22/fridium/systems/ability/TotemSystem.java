package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: runs {@link TotemComponent}s. Each acts through its def's {@link TotemAction} and then its upgrades once every period, and
 * loses health at a steady rate that would bring it from full to 0 in exactly its lifetime, so every hit it takes makes it
 * stand shorter. That loss is no hit: nothing hears of it. At 0 health, worn out or destroyed, it stops acting and
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem} removes it; an action due on the tick it wears out still
 * happens first. Actions run after the iteration, since they may spawn projectiles.
 */
public final class TotemSystem implements GameSystem {
    private final HitResolver hits;
    private final Targeting targets = new Targeting();
    /**
     * Actions due this tick, run once every totem has been counted down.
     */
    private final List<Due> due = new ArrayList<>();

    public TotemSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TotemComponent.class, HealthComponent.class, (e, totem, health) -> {
            if (!Combat.alive(e)) return;
            totem.timer -= delta;
            if (totem.timer <= 0) {
                totem.timer += totem.def.period();
                e.getComponent(TransformComponent.class).ifPresent(t -> due.add(new Due(totem.def.action(),
                    new TotemAction.Pulse(world, hits, targets, e, totem.owner, t.pos, totem.radius,
                        totem.power, totem.strength, totem.upgrades))));
            }
            health.set(health.current() - health.max() / totem.lifetime * delta);
        });
        if (due.isEmpty()) return;
        targets.refresh(world);
        for (var d : due) {
            d.action.act(d.pulse);
            for (var upgrade : d.pulse.upgrades()) upgrade.act(d.pulse);
        }
        due.clear();
    }

    private record Due(TotemAction action, TotemAction.Pulse pulse) {
    }
}
