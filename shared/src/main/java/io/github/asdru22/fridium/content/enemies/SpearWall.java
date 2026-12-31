package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.perks.WalledFront;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Mobs with this ability protect each other's front while they stand close: a line on the floor links them, and hits
 * from the front do less until someone gets behind one or pulls them apart. Always on, nothing to charge or interrupt.
 *
 * @param range tiles from the middle of one to the body of another within which they are linked
 * @param taken share of the damage a linked one still takes from the front, however many it is linked to
 */
public record SpearWall(float range, double taken) implements MobAbility {
    @Override
    public void give(Entity mob) {
        mob.addComponent(SpearWallComponent.class, new SpearWallComponent(range))
            .getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of()))
            .add(SpearWall.class, new WalledFront(taken));
    }
}
