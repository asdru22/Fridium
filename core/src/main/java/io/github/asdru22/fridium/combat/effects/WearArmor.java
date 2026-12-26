package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.perks.FrontArmor;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;

/**
 * Whoever has the effect takes only {@code taken} of the damage of hits from the front ({@link FrontArmor}).
 */
public record WearArmor(double taken) implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(WearArmor.class, new FrontArmor(taken));
    }

    @Override
    public void end(World world, Entity e) {
        e.getComponent(PerksComponent.class).ifPresent(perks -> perks.remove(WearArmor.class));
    }
}
