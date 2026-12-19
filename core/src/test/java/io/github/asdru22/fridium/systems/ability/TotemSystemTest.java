package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.combat.totems.HealAllies;
import io.github.asdru22.fridium.combat.totems.PulseDamage;
import io.github.asdru22.fridium.combat.totems.ShootNearest;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.DomeComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.TotemSpawner;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class TotemSystemTest {
    private final World world = new World().addSystem(new TotemSystem(new HitResolver(new SplittableRandom(1))));

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private static TotemDef totem(float lifetime, float period, float radius, TotemAction action) {
        return TotemDef.builder("test")
            .sprite(Sprites.MISSING_ENTITY)
            .lifetime(lifetime)
            .period(period)
            .radius(radius)
            .area(AreaLook.DANGER)
            .action(action)
            .build();
    }

    private Entity plant(TotemDef def, Entity owner) {
        var at = owner.getComponent(TransformComponent.class).orElseThrow().pos;
        return TotemSpawner.spawn(world, def, owner, at.x, at.y, at.z);
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds - 1e-4f; t += 0.25f) world.update(0.25f);
    }

    @Test
    void actsEveryPeriodAndCrumblesAtTheEndOfItsLifetime() {
        var owner = actor(Team.HEROES, 1, 1);
        int[] fired = {0};
        var totem = plant(totem(3.5f, 1, 2, pulse -> fired[0]++), owner);

        run(0.75f);
        assertEquals(0, fired[0], "the first action comes one period after planting");
        run(0.25f);
        assertEquals(1, fired[0]);
        run(2.25f);
        assertEquals(3, fired[0]);
        assertTrue(world.contains(totem));
        run(0.25f);
        assertFalse(world.contains(totem), "gone once its lifetime is up");
        run(2);
        assertEquals(3, fired[0]);
    }

    @Test
    void pulseHurtsFoesInItsRadiusButNeverAllies() {
        var owner = actor(Team.HEROES, 1, 1);
        var ally = actor(Team.HEROES, 2, 1);
        var foe = actor(Team.MONSTERS, 1, 2);
        var farFoe = actor(Team.MONSTERS, 5, 1);
        var totem = plant(totem(10, 1, 2, new PulseDamage(10, 0)), owner);
        assertEquals(Team.HEROES, totem.getComponent(TeamComponent.class).orElseThrow().team(), "on its owner's team");

        run(1);
        assertTrue(health(foe) < 100);
        assertEquals(100, health(farFoe), "out of reach");
        assertEquals(100, health(ally));
        assertEquals(100, health(owner));
    }

    @Test
    void healingHealsAlliesInItsRadiusButNotFoes() {
        var owner = actor(Team.HEROES, 1, 1);
        var ally = actor(Team.HEROES, 2, 1);
        var foe = actor(Team.MONSTERS, 1, 2);
        for (var e : new Entity[]{owner, ally, foe}) e.getComponent(HealthComponent.class).orElseThrow().set(50);
        plant(totem(10, 1, 2, new HealAllies(5)), owner);

        run(1);
        assertEquals(55, health(owner));
        assertEquals(55, health(ally));
        assertEquals(50, health(foe));
    }

    @Test
    void shieldGivesDefenseToAlliesInsideUntilShortlyAfterTheyLeave() {
        var owner = shieldable(actor(Team.HEROES, 1, 1));
        var foe = shieldable(actor(Team.MONSTERS, 2, 1));
        var totem = plant(Totems.SHIELD, owner);
        assertTrue(totem.hasComponent(DomeComponent.class), "shows a dome");
        assertFalse(totem.hasComponent(AreaComponent.class), "and no circle");

        run(Totems.SHIELD.period());
        assertEquals(5, defense(owner));
        assertEquals(0, defense(foe), "foes are not shielded");

        owner.getComponent(TransformComponent.class).orElseThrow().pos.x = 1 + Totems.SHIELD.radius() + 1;
        run(1);
        tickEffects(owner, 1);
        assertEquals(0, defense(owner), "lost soon after leaving the dome");
    }

    private static Entity shieldable(Entity e) {
        return e.addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent());
    }

    private static double defense(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow().value(Stat.DEFENSE);
    }

    private static void tickEffects(Entity e, float seconds) {
        e.getComponent(EffectsComponent.class).orElseThrow()
            .tick(e.getComponent(StatsComponent.class).orElseThrow(), seconds);
    }

    @Test
    void sentryShootsOnlyAFoeWithinItsRadius() {
        var owner = actor(Team.HEROES, 1, 1);
        var foe = actor(Team.MONSTERS, 6, 1);
        plant(totem(10, 1, 3, new ShootNearest(Projectiles.BOLT, 10, 5, 0)), owner);

        run(1);
        assertTrue(world.first(ProjectileComponent.class).isEmpty(), "the only foe is out of reach");

        foe.getComponent(TransformComponent.class).orElseThrow().pos.x = 3;
        run(1);
        var shot = world.first(ProjectileComponent.class).orElseThrow();
        assertTrue(shot.getComponent(io.github.asdru22.fridium.components.physics.VelocityComponent.class)
            .orElseThrow().v.x > 0, "flies toward the foe");
    }

    @Test
    void nobodyGoesAfterATotem() {
        var owner = actor(Team.HEROES, 1, 1);
        var totem = plant(totem(10, 1, 2, pulse -> {
        }), owner);
        world.despawn(owner);
        world.update(0);
        var targeting = new Targeting();
        targeting.refresh(world);
        assertTrue(world.contains(totem));
        var monster = world.spawn().addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        assertNull(targeting.nearestHostile(monster, new com.badlogic.gdx.math.Vector3(1, 1, 0)),
            "a totem has no health, so it is no target");
    }
}
