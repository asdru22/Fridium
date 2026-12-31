package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.ReturningComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.Map;

/**
 * When Rain Shots is over, every arrow of the hero that is stuck, in the ground or in a foe, flies back to it at
 * {@code speed} tiles per second, through walls, and deals {@code damage} once to each foe in its way: also to the one it
 * was stuck in.
 */
public record Recall(double damage, float speed) implements RainUpgrade {
    @Override
    public void ended(World world, Entity self) {
        var home = self.getComponent(TransformComponent.class)
            .map(t -> HitboxComponent.middle(self, t.pos)).orElse(null);
        if (home == null) return;
        // Where each one starts, spawned after iterating.
        var starts = new ArrayList<Vector3>();
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (arrow, p, t) -> {
            if (!p.kept || p.flying() || !Credit.sameHero(p.shooter, self)) return;
            starts.add(new Vector3(t.pos));
            world.despawn(arrow);
        });
        world.eachEntity(StuckArrowsComponent.class, TransformComponent.class, (foe, stuck, t) -> {
            for (int i = stuck.take(self); i > 0; i--) starts.add(new Vector3(t.pos).add(0, 0, Launch.HEIGHT));
        });
        var hit = ArrowRainAbility.hit(self, damage);
        for (var start : starts) {
            var velocity = Launch.straightAt(start, home, speed);
            var arrow = ProjectileSpawner.spawn(world, Projectiles.RETURNING_ARROW, self, start, velocity,
                new Vector2(velocity.x, velocity.y).nor(), 0, hit);
            // Its own frames, or of many arrows through one foe only the first would hurt it.
            arrow.getComponent(ProjectileComponent.class).orElseThrow().source = arrow;
            arrow.addComponent(ReturningComponent.class, new ReturningComponent(self, speed));
        }
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", ArrowRainAbility.damage(stats, damage));
    }
}
