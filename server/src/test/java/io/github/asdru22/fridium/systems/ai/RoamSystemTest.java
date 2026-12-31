package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class RoamSystemTest {
    /**
     * Open floor with a wall block right of the orc's home, so some random points land on walls.
     */
    private static final Level LEVEL = Level.parse(
        "........................",
        "........................",
        "........................",
        "......##................",
        "......##................",
        "......##................",
        "........................",
        "........................",
        "P.......................");

    private final NavGrids grids = new NavGrids(LEVEL);
    private final World world = new World();

    private Entity orc(float f, float g) {
        return EnemySpawner.spawn(world, Enemies.ORC, f, g);
    }

    private static RoamComponent roam(Entity e) {
        return e.getComponent(RoamComponent.class).orElseThrow();
    }

    private static TransformComponent at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow();
    }

    @Test
    void roamTargetsStayWithinTheRadiusOnWalkableTiles() {
        world.addSystem(new RoamSystem(grids, new SplittableRandom(3)));
        var orc = orc(5, 4);
        var roam = roam(orc);
        int picked = 0;
        for (int i = 0; i < 300; i++) {
            roam.stop(0);
            world.update(0.05f);
            if (!roam.walking) continue;
            picked++;
            var d = roam.destination;
            assertTrue(Vector2.dst(d.x, d.y, roam.home.x, roam.home.y) <= roam.radius + 1e-4f, "within the radius");
            assertFalse(Float.isNaN(grids.of(HitboxComponent.of(orc)).height(d.x, d.y)), "where one fits");
            assertTrue(grids.of(HitboxComponent.of(orc)).roomAt(d.x, d.y, Movers.climb(orc)), "with room to stand");
        }
        assertTrue(picked > 250, "almost always finds a point");
    }

    @Test
    void aRoamingMobWaitsAfterArriving() {
        world.addSystem(new RoamSystem(grids, new SplittableRandom(3)));
        var orc = orc(5, 4);
        var roam = roam(orc);
        world.update(0.05f);
        assertTrue(roam.walking);
        at(orc).pos.set(roam.destination);
        world.update(0.05f);
        assertFalse(roam.walking, "arrived");
        assertTrue(roam.timer >= RoamSystem.MIN_WAIT && roam.timer <= RoamSystem.MAX_WAIT);
    }

    @Test
    void aMobPastItsLeashWalksHomeIgnoringHeroes() {
        world.addSystem(new RoamSystem(grids, new SplittableRandom(3))).addSystem(new ChaseSystem(grids));
        var orc = orc(2, 4);
        var roam = roam(orc);
        // Past radius 3 + loseRange 9 from home, with a hero right beside it on the far side.
        at(orc).pos.set(16, 4, Level.FLOOR_H);
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(17, 4, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        world.update(0.05f);
        world.update(0.05f);
        assertTrue(roam.returning);
        assertTrue(orc.getComponent(VelocityComponent.class).orElseThrow().v.x < 0, "heads home, away from the hero");

        at(orc).pos.set(roam.home);
        world.update(0.05f);
        assertFalse(roam.returning, "home again");
    }

    @Test
    void aChasingMobGivesUpPastItsLeash() {
        world.addSystem(new RoamSystem(grids, new SplittableRandom(3))).addSystem(new ChaseSystem(grids));
        var orc = orc(2, 4);
        hero(4, 4);
        world.update(0.05f);
        assertTrue(orc.getComponent(ChaseAIComponent.class).orElseThrow().chasing);

        // Kited past radius 3 + loseRange 9 from home, the hero always close by.
        at(orc).pos.set(16, 4, Level.FLOOR_H);
        hero(17, 4);
        world.update(0.05f);
        assertTrue(roam(orc).returning);
        assertFalse(orc.getComponent(ChaseAIComponent.class).orElseThrow().chasing);
    }

    @Test
    void aMobWalkingHomeDoesNotStrike() {
        var rng = new SplittableRandom(3);
        world.addSystem(new StrikeSystem(rng, new HitResolver(rng)));
        var orc = orc(5, 4);
        var strike = orc.getComponent(StrikeComponent.class).orElseThrow();
        hero(6, 4);
        roam(orc).returning = true;
        world.update(0.05f);
        assertFalse(strike.windingUp());

        roam(orc).returning = false;
        world.update(0.05f);
        assertTrue(strike.windingUp(), "strikes again once home");
    }

    private void hero(float f, float g) {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }
}
