package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Reinforcements;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A mob with this ability calls others to its side while it fights.
 */
public record CallToArms(Reinforcements call) implements MobAbility {
    @Override
    public void give(Entity mob) {
        mob.addComponent(ReinforcementsComponent.class, new ReinforcementsComponent(call));
    }
}
