package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class InvisibilityTest {
    private static final Level LEVEL = Level.parse(
        "........................",
        "........................",
        "........................",
        "P.......................");

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World()
        .addSystem(new EffectRuleSystem())
        .addSystem(new AggroSystem())
        .addSystem(new ChaseSystem(new NavGrids(LEVEL)))
        .addSystem(new StrikeSystem(new SplittableRandom(2), hits));

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private static void hide(Entity e, float seconds) {
        e.getComponent(EffectsComponent.class).orElseThrow()
            .apply(e.getComponent(StatsComponent.class).orElseThrow(), Effects.INVISIBLE, seconds);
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

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds; t += 0.05f) world.update(0.05f);
    }

    @Test
    void aMobDoesNotNoticeAHiddenHeroNearby() {
        var orc = orc(1, 1);
        var hero = hero(3, 1);
        hide(hero, 10);
        run(1);
        assertTrue(hero.hasComponent(HiddenComponent.class));
        assertEquals(0, vx(orc), 1e-4f, "does not chase");
    }

    @Test
    void aMobDoesNotStrikeAHiddenHeroInReach() {
        orc(1, 1);
        var hero = hero(2, 1);
        hide(hero, 10);
        run(3);
        assertEquals(1000, health(hero), 1e-9, "never strikes");
    }

    @Test
    void aMobHitByAHiddenHeroChasesIt() {
        var orc = orc(1, 1);
        var hero = hero(5, 1);
        hide(hero, 30);
        world.update(0.05f);
        hit(hero, orc);
        world.update(0.05f);
        assertTrue(vx(orc) > 0, "goes after the attacker");
    }

    @Test
    void aMobHitByAHiddenHeroStrikesBack() {
        var orc = orc(1, 1);
        var hero = hero(2, 1);
        hide(hero, 30);
        world.update(0.05f);
        hit(hero, orc);
        run(3);
        assertTrue(health(hero) < 1000, "strikes it");
    }

    @Test
    void hidingCalmsMobsAngryWithTheHero() {
        var orc = orc(1, 1);
        var hero = hero(20, 1);
        hit(hero, orc);
        world.update(0.05f);
        assertSame(hero, aggro(orc).target);

        hide(hero, 10);
        world.update(0.05f);
        assertNull(aggro(orc).target);
        assertEquals(0, vx(orc), 1e-4f, "stops chasing");
    }

    @Test
    void theMobNoticesTheHeroAgainWhenTheEffectEnds() {
        var orc = orc(1, 1);
        var hero = hero(3, 1);
        hide(hero, 0.5f);
        run(0.3f);
        assertEquals(0, vx(orc), 1e-4f);
        hero.getComponent(EffectsComponent.class).orElseThrow()
            .end(hero.getComponent(StatsComponent.class).orElseThrow(), Effects.INVISIBLE);
        world.update(0.05f);
        assertFalse(hero.hasComponent(HiddenComponent.class));
        assertTrue(vx(orc) > 0, "chases once seen");
    }

    @Test
    void alliesStillSeeAHiddenHero() {
        var hero = hero(3, 1);
        var friend = hero(4, 1);
        hide(hero, 10);
        world.update(0.05f);
        var targets = new Targeting();
        targets.refresh(world);
        var seen = new ArrayList<Entity>();
        targets.eachAlly(friend, friend.getComponent(TransformComponent.class).orElseThrow().pos, new Sphere(5), seen::add);
        assertTrue(seen.contains(hero));
    }
}
