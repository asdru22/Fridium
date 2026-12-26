package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A mob with this ability shows the area around it on the floor, then hits everyone in it who has no cover.
 */
public record GroundSlam(Slam slam) implements MobAbility {
    @Override
    public void give(Entity mob) {
        mob.addComponent(SlamComponent.class, new SlamComponent(slam));
    }
}
