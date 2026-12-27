package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Server side, on a mob the level placed: the camp it stands in, so a hit on one wakes them all. The mobs of a camp hold
 * the same list, which keeps the dead ones too.
 */
public record CampComponent(List<Entity> mobs) implements Component {
    /**
     * Wakes the others as {@code attacker} hits {@code hit}, one of the camp. Those already after somebody keep to it;
     * one after {@code attacker} stays angry for longer.
     */
    public void wake(Entity hit, Entity attacker) {
        for (var mob : mobs) {
            if (mob == hit) continue;
            boolean chasing = mob.getComponent(ChaseAIComponent.class).filter(ai -> ai.chasing).isPresent();
            mob.getComponent(AggroComponent.class)
                .filter(aggro -> aggro.target == attacker || aggro.target == null && !chasing)
                .ifPresent(aggro -> aggro.provoke(attacker));
        }
    }
}
