package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.perks.RushBreak;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * A mob with this ability shows a line on the floor toward the hero it chases, then rushes along it and hits everyone in
 * the way. While it winds up, a hero's hit from behind interrupts it, unless the {@link Rush} says none does. One player
 * alone can step aside too, so it is also done against one.
 */
public record BullRush(Rush rush) implements MobAbility {
    @Override
    public void give(Entity mob) {
        mob.addComponent(RushComponent.class, new RushComponent(rush));
        if (rush.interruptible()) mob.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of()))
            .add(BullRush.class, new RushBreak());
    }

    @Override
    public boolean alone() {
        return true;
    }
}
