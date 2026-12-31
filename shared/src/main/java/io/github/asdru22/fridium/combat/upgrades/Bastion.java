package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.BastionComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * While Guard is up, allies behind the hero within {@code cover} take no damage, and when it ends {@code share} of
 * all the damage blocked meanwhile (0.5 for half), theirs included, bursts out on every foe within {@code reach},
 * {@code most} at most, grown by the level of the hero's weapon as the
 * blocked damage grows with the foes. It ends in a burst for any reason but the hero's death; leaving the level forgets what was
 * blocked. {@link io.github.asdru22.fridium.systems.ability.BastionSystem} does both, through a
 * {@link BastionComponent}.
 */
public record Bastion(ReachShape cover, double share, double most, HitArea reach) implements BraceUpgrade {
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
     * What the burst of a hero of {@code strength} deals once {@code blocked} damage was blocked.
     */
    public double burst(double blocked, Strength strength) {
        return Math.min(most * strength.damage(), blocked * share);
    }

    /**
     * The guard is over without a burst.
     */
    @Override
    public void forgotten(Entity self) {
        self.removeComponent(BastionComponent.class);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("cover", (double) cover.width(), "share", share * 100, "most", most * stats.strength().damage(), "radius", (double) reach.width());
    }
}
