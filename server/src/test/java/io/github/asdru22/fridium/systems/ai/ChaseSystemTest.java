package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.CampComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ChaseSystemTest {
    private static final Level LEVEL = Level.parse(
        "........................",
        "........................",
        "........................",
        "P.......................");

    private final World world = new World()
        .addSystem(new AggroSystem())
        .addSystem(new ChaseSystem(new NavGrids(LEVEL)));
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private Entity orc(float f, float g) {
        return EnemySpawner.spawn(world, Enemies.ORC, f, g);
    }

    private void hit(Entity attacker, Entity target) {
        hits.land(attacker, target, new Hit(1, false, Hit.Kind.RANGED), new Vector2(1, 0), 0);
    }

    private static float vx(Entity e) {
        return e.getComponent(VelocityComponent.class).orElseThrow().v.x;
    }

    private static AggroComponent aggro(Entity e) {
        return e.getComponent(AggroComponent.class).orElseThrow();
    }

    @Test
    void aHitFromBeyondAggroRangeMakesTheMobChase() {
        var orc = orc(1, 1);
        var hero = hero(20, 1);
        world.update(0.05f);
        assertEquals(0, vx(orc), 1e-4f, "too far to notice");

        hit(hero, orc);
        world.update(0.05f);
        assertSame(hero, aggro(orc).target);
        assertTrue(vx(orc) > 0, "goes after the attacker");
    }

    @Test
    void theMobCalmsDownWhenTheTimerEnds() {
        var orc = orc(1, 1);
        var hero = hero(20, 1);
        hit(hero, orc);
        float seconds = EnemyDef.Chase.AGGRO_SECONDS;
        for (float t = 0; t < seconds - 0.1f; t += 0.05f) world.update(0.05f);
        assertTrue(vx(orc) > 0, "still angry just before the end");
        for (int i = 0; i < 4; i++) world.update(0.05f);
        assertNull(aggro(orc).target);
        assertEquals(0, vx(orc), 1e-4f, "stops once calm");
    }

    @Test
    void theMobCalmsDownWhenItsTargetDies() {
        var orc = orc(1, 1);
        var hero = hero(20, 1);
        hit(hero, orc);
        hero.getComponent(HealthComponent.class).orElseThrow().set(0);
        world.update(0.05f);
        assertNull(aggro(orc).target);
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private void fight() {
        world.addSystem(new StrikeSystem(new SplittableRandom(1), hits));
        for (int i = 0; i < 100; i++) world.update(0.05f);
    }

    @Test
    void aTauntedMobHitsOnlyItsTaunter() {
        var orc = orc(5, 1);
        var nearer = hero(4.5f, 1);
        var taunter = hero(6, 1);
        aggro(orc).taunt(taunter, 10);

        fight();
        assertEquals(100, health(nearer));
        assertTrue(health(taunter) < 100, "strikes the taunter");
    }

    @Test
    void anAngryMobThatWasNotTauntedHitsTheNearest() {
        var orc = orc(5, 1);
        var nearer = hero(4.5f, 1);
        var attacker = hero(6, 1);
        hit(attacker, orc);

        fight();
        assertTrue(health(nearer) < 100);
        assertEquals(100, health(attacker));
    }

    @Test
    void aPetsHitAngersTheMobWithItsOwner() {
        var orc = orc(1, 1);
        var owner = hero(20, 1);
        var pet = PetSpawner.spawn(world, Pets.WOLF, owner, 2, 1, Level.FLOOR_H);
        hit(pet, orc);
        assertSame(owner, aggro(orc).target);
    }

    private void camp(Entity... mobs) {
        var camp = new CampComponent(List.of(mobs));
        for (var mob : mobs) mob.addComponent(CampComponent.class, camp);
    }

    @Test
    void aHitOnOneOfACampWakesAllOfItAndNobodyElse() {
        Entity hit = orc(1, 1), mate = orc(1, 3), stranger = orc(3, 2);
        camp(hit, mate);
        var hero = hero(20, 1);
        hit(hero, hit);
        world.update(0.05f);
        assertSame(hero, aggro(mate).target);
        assertTrue(vx(mate) > 0, "comes along");
        assertNull(aggro(stranger).target);
        assertEquals(0, vx(stranger), 1e-4f);
    }

    @Test
    void aMateAlreadyAfterSomebodyKeepsToThem() {
        Entity hit = orc(10, 0), angry = orc(10, 2), chasing = orc(5, 3);
        camp(hit, angry, chasing);
        Entity near = hero(3, 3), far = hero(22, 1);
        hit(near, angry);
        aggro(hit).calm();
        aggro(chasing).calm();
        world.update(0.05f);
        assertTrue(vx(chasing) < 0, "it noticed the near one");

        hit(far, hit);
        assertSame(far, aggro(hit).target);
        assertSame(near, aggro(angry).target);
        assertNull(aggro(chasing).target);
        world.update(0.05f);
        assertTrue(vx(chasing) < 0);
    }

    @Test
    void hittingOneAgainKeepsItsMatesAngry() {
        Entity hit = orc(1, 1), mate = orc(1, 3);
        camp(hit, mate);
        var hero = hero(20, 1);
        hit(hero, hit);
        aggro(mate).left = 1;
        hit(hero, hit);
        assertEquals(EnemyDef.Chase.AGGRO_SECONDS, aggro(mate).left);
    }
}
