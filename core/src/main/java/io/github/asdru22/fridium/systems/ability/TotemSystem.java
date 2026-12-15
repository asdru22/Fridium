package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: runs {@link TotemComponent}s. Each acts through its def's {@link TotemAction} once every period, and is
 * despawned when its lifetime runs out; an action due on the same tick still happens first. Actions run after the
 * iteration, since they may spawn projectiles.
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
        world.eachEntity(TotemComponent.class, TransformComponent.class, (e, totem, t) -> {
            totem.timer -= delta;
            if (totem.timer <= 0) {
                totem.timer += totem.def.period();
                due.add(new Due(totem.def.action(), new TotemAction.Pulse(world, hits, targets, e, totem.owner, t.pos,
                    totem.def.radius())));
            }
            totem.lifeLeft -= delta;
            if (totem.lifeLeft <= 0) world.despawn(e);
        });
        if (due.isEmpty()) return;
        targets.refresh(world);
        for (var d : due) d.action.act(d.pulse);
        due.clear();
    }

    private record Due(TotemAction action, TotemAction.Pulse pulse) {
    }
}
