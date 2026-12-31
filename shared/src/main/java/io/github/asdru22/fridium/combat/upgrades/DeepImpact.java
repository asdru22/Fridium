package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Of the foes a rain hits, the one nearest its middle takes {@code times} as much damage.
 */
public record DeepImpact(double times) implements RainUpgrade {
    @Override
    public Hit striking(World world, Entity self, Entity foe, Vector3 middle, Hit hit) {
        return nearest(world, self, middle) == foe ? hit.scaled(times) : hit;
    }

    /**
     * The living foe of {@code self} nearest to {@code middle}, or null.
     */
    private static Entity nearest(World world, Entity self, Vector3 middle) {
        var nearest = new Entity[1];
        float[] closest = {Float.POSITIVE_INFINITY};
        world.eachEntity(HealthComponent.class, TransformComponent.class, (e, health, t) -> {
            float distance = HitboxComponent.of(e).gap(middle, t.pos).length();
            if (e == self || distance >= closest[0] || !Combat.alive(e) || HitResolver.allied(self, e)) return;
            closest[0] = distance;
            nearest[0] = e;
        });
        return nearest[0];
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("times", times);
    }
}
