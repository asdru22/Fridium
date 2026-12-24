package io.github.asdru22.fridium.systems.ai;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ScoutShotTest {
    private static final Level LEVEL = Level.parse(
        "............",
        "............",
        "P...........");

    private final World world = new World();

    private Entity hero(float f) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, 1, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    @Test
    void theScoutHitsFromAfarWithAStone() {
        var rng = new SplittableRandom(1);
        var hits = new HitResolver(rng);
        var nav = NavGrid.of(LEVEL);
        world.addSystem(new ChaseSystem(nav))
            .addSystem(new StrikeSystem(rng, hits, nav))
            .addSystem(new PhysicsSystem(LEVEL))
            .addSystem(new ProjectileSystem(rng, LEVEL, hits));
        var scout = EnemySpawner.spawn(world, Enemies.ORC_SCOUT, 2, 1);
        var hero = hero(6.5f);

        boolean flew = false;
        for (int i = 0; i < 60; i++) {
            world.update(1 / 60f);
            flew |= world.first(ProjectileComponent.class).isPresent();
        }

        assertTrue(flew, "shoots a projectile");
        assertTrue(hero.getComponent(HealthComponent.class).orElseThrow().current() < 100, "which lands");
        assertTrue(scout.getComponent(TransformComponent.class).orElseThrow().pos.x < 4, "without closing in");
    }
}
