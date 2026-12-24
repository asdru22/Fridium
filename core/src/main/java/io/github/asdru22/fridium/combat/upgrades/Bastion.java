package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.BastionComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * While Guard is up, allies behind the hero within {@code cover} tiles take no damage, and when it ends {@code share} of
 * all the damage blocked meanwhile (0.5 for half), theirs included, bursts out on every foe within {@code radius}
 * tiles, {@code most} at most. It ends in a burst for any reason but the hero's death; leaving the level forgets what was
 * blocked. {@link io.github.asdru22.fridium.systems.ability.BastionSystem} does both, through a
 * {@link BastionComponent}.
 */
public record Bastion(float cover, double share, double most, float radius) implements BraceUpgrade {
    @Override
    public void tick(World world, Entity self, float delta) {
        guard(self);
    }

    @Override
    public void blocked(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        guard(self).blocked += blocked.amount();
    }

    @Override
    public void ended(World world, Entity self) {
        self.getComponent(BastionComponent.class).ifPresent(guard -> guard.over = true);
    }

    private BastionComponent guard(Entity self) {
        return self.getOrAdd(BastionComponent.class, () -> new BastionComponent(this));
    }

    /**
     * What the burst deals once {@code blocked} damage was blocked.
     */
    public double burst(double blocked) {
        return Math.min(most, blocked * share);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("cover", (double) cover, "share", share * 100, "most", most, "radius", (double) radius);
    }
}
