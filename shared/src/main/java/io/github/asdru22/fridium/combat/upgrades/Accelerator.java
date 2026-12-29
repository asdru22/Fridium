package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.HastenedComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * A projectile of the hero or an ally of it, pets and totems included, that flies through the wire or field goes on faster
 * by the share {@code faster} (0.4 for 40%), the same way, and deals the share {@code more} more damage. Once per
 * projectile, however many wires it crosses.
 */
public record Accelerator(double faster, double more) implements WireUpgrade {
    @Override
    public void crossed(WireComponent wire, Entity projectile, ProjectileComponent shot) {
        if (projectile.hasComponent(HastenedComponent.class) || !HitResolver.allied(wire.owner, shot.shooter)) return;
        projectile.addComponent(HastenedComponent.class, new HastenedComponent((float) (1 + faster)));
        shot.power *= 1 + more;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("faster", faster * 100, "more", more * 100);
    }
}
