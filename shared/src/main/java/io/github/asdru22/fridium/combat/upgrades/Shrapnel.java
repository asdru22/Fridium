package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Arrows that burst in a foe also deal {@code damage} to the others within {@code reach} of its middle, even if they
 * killed it.
 */
public record Shrapnel(double damage, ReachShape reach) implements RainUpgrade {
    /**
     * Seconds the circle it reached shows.
     */
    private static final float FLASH = 0.3f;

    @Override
    public void burst(World world, HitResolver hits, Entity self, Entity foe) {
        foe.getComponent(TransformComponent.class).ifPresent(t -> spread(world, hits, self, foe, t.pos));
    }

    private void spread(World world, HitResolver hits, Entity self, Entity burst, Vector3 at) {
        AreaFlash.spawn(world, at, reach.width(), AreaLook.SHRAPNEL, FLASH);
        var middle = HitboxComponent.middle(burst, at);
        var hit = ArrowRainAbility.hit(self, damage);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (foe != burst && hits.canFollowUp(self, foe) && reach.reaches(HitboxComponent.of(foe).gap(middle, t.pos)))
                hits.followUp(self, foe, hit, new Vector2(), 0);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", ArrowRainAbility.damage(stats, damage), "radius", (double) reach.width());
    }
}
