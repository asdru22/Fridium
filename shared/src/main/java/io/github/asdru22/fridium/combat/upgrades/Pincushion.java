package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.KeptArrows;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Arrows shot and dropped during Rain Shots stay stuck in each foe they hit; once {@code most} of one hero's are in the
 * same foe they burst, all gone, for {@code damage}.
 */
public record Pincushion(int most, double damage) implements RainUpgrade {
    @Override
    public void stuck(Entity self, Entity foe) {
        var bunch = foe.getOrAdd(StuckArrowsComponent.class, StuckArrowsComponent::new).add(self, KeptArrows.SECONDS);
        if (bunch.count >= most) bunch.bursting = true;
    }

    @Override
    public void burst(World world, HitResolver hits, Entity self, Entity foe) {
        // The last arrow hit it this very moment, which must not save it from this.
        if (hits.canFollowUp(self, foe))
            hits.followUp(self, foe, ArrowRainAbility.hit(self, damage), new Vector2(), 0);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("most", (double) most, "damage", ArrowRainAbility.damage(stats, damage));
    }
}
