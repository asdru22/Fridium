package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.combat.totems.HealAllies;
import io.github.asdru22.fridium.combat.totems.PulseDamage;
import io.github.asdru22.fridium.combat.totems.ShootNearest;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.DomeComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.TotemSpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class TotemSystemTest {
    private static final Level LEVEL = Level.parse(
        "............",
        "............",
        "............",
        "P...........");

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World().addSystem(new TotemSystem(hits)).addSystem(new DeathSystem());

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 100))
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
        return plant(def, owner, TotemBoost.NONE);
    }

    private Entity plant(TotemDef def, Entity owner, TotemBoost boost) {
        var at = owner.getComponent(TransformComponent.class).orElseThrow().pos;
        return TotemSpawner.spawn(world, def, owner, "test", boost, at.x, at.y, at.z);
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds - 1e-4f; t += 0.25f) world.update(0.25f);
    }

    @Test
    void actsEveryPeriodAndWearsOutAtTheEndOfItsLifetime() {
        var owner = actor(Team.HEROES, 1, 1);
        int[] fired = {0};
        var totem = plant(totem(4, 1, 2, pulse -> fired[0]++), owner);

        run(0.75f);
        assertEquals(0, fired[0], "the first action comes one period after planting");
        run(0.25f);
        assertEquals(1, fired[0]);
        run(2.75f);
        assertEquals(3, fired[0]);
        assertTrue(Combat.alive(totem));
        run(0.25f);
        assertFalse(Combat.alive(totem), "worn out once its lifetime is up");
        assertEquals(4, fired[0], "the action due on its last tick still happens");
        run(2);
        assertFalse(world.contains(totem), "gone once it has faded");
        assertEquals(4, fired[0], "a dying totem does nothing");
    }

    /**
     * Ticks of {@link Network#TICK} until {@code totem} is worn out or destroyed.
     */
    private int ticksStanding(Entity totem) {
        int ticks = 0;
        for (; Combat.alive(totem); ticks++) world.update(Network.TICK);
        return ticks;
    }

    @Test
    void standsForItsLifetimeWhateverItsHealth() {
        for (double health : new double[]{1, 45, 100, 333}) {
            var owner = actor(Team.HEROES, 1, 1);
            owner.getComponent(StatsComponent.class).orElseThrow().with(Stat.MAX_HEALTH, health);
            int[] fired = {0};
            var totem = plant(totem(8, 1, 2, pulse -> fired[0]++), owner);
            assertEquals(health / 2, health(totem), 1e-6, "half its owner's max health");
            assertEquals(8 * Network.TICK_RATE, ticksStanding(totem));
            assertEquals(8, fired[0], "the last action, due as it wears out, is not lost to rounding");
        }
    }

    @Test
    void aHitForHalfItsHealthHalvesItsTime() {
        var totem = plant(totem(8, 1, 2, pulse -> {
        }), actor(Team.HEROES, 1, 1));
        var foe = actor(Team.MONSTERS, 2, 1);
        hits.land(foe, totem, new Hit(health(totem) / 2, false, Hit.Kind.MELEE), new Vector2(1, 0), 3);
        assertFalse(totem.hasComponent(KnockbackComponent.class), "it stays where it stands");
        assertEquals(4 * Network.TICK_RATE, ticksStanding(totem), 1);
    }

    @Test
    void wearingDownIsNoHit() {
        var totem = plant(totem(8, 1, 2, pulse -> {
        }), actor(Team.HEROES, 1, 1));
        run(4);
        assertEquals(25, health(totem), 1e-4);
        assertFalse(totem.hasComponent(HitsTakenComponent.class));
        assertFalse(totem.hasComponent(InvulnerableComponent.class));
    }

    @Test
    void aDestroyedTotemDoesNothing() {
        int[] fired = {0};
        var totem = plant(totem(8, 1, 2, pulse -> fired[0]++), actor(Team.HEROES, 1, 1));
        run(0.75f);
        hits.land(actor(Team.MONSTERS, 2, 1), totem, new Hit(500, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        run(3);
        assertEquals(0, fired[0]);
        assertFalse(world.contains(totem));
    }

    @Test
    void plantingAgainReplacesTheOldestFromTheSameSourceOnly() {
        var owner = actor(Team.HEROES, 1, 1);
        var def = totem(8, 1, 2, pulse -> {
        });
        var first = plant(def, owner);
        var others = plant(def, actor(Team.HEROES, 3, 1));
        var artefacts = TotemSpawner.spawn(world, def, owner, "artefact.test", TotemBoost.NONE, 1, 1, Level.FLOOR_H);
        run(1);
        var second = plant(def, owner);
        run(0.25f);
        assertFalse(world.contains(first), "one stands per owner and source");
        for (var e : new Entity[]{second, others, artefacts}) assertTrue(world.contains(e));
    }

    @Test
    void aBoostAddsHealthWithoutTimeAndTimeWithoutHealth() {
        var def = totem(8, 1, 2, pulse -> {
        });
        var sturdy = plant(def, actor(Team.HEROES, 1, 1), new TotemBoost(0, 1.5, 1, 1));
        assertEquals(75, health(sturdy), 1e-6);
        assertEquals(8 * Network.TICK_RATE, ticksStanding(sturdy));
        var lasting = plant(def, actor(Team.HEROES, 1, 1), new TotemBoost(4, 1, 1, 1));
        assertEquals(50, health(lasting), 1e-6);
        assertEquals(12 * Network.TICK_RATE, ticksStanding(lasting));
    }

    @Test
    void itsActionLearnsHowStrongItIs() {
        float[] power = {0};
        plant(totem(8, 1, 2, pulse -> power[0] = pulse.power()), actor(Team.HEROES, 1, 1), new TotemBoost(0, 1, 1.2f, 1));
        run(1);
        assertEquals(1.2f, power[0]);
    }

    @Test
    void withRoomForTwoTheThirdReplacesTheOldest() {
        var owner = actor(Team.HEROES, 1, 1);
        var def = totem(8, 1, 2, pulse -> {
        });
        var two = new TotemBoost(0, 1, 1, 2);
        var first = plant(def, owner, two);
        var second = plant(def, owner, two);
        run(0.25f);
        assertTrue(world.contains(first) && world.contains(second));
        var third = plant(def, owner, two);
        run(0.25f);
        assertFalse(world.contains(first));
        assertTrue(world.contains(second) && world.contains(third));
    }

    @Test
    void aHeroBackFromDeathStillReplacesItsOldTotem() {
        var def = totem(8, 1, 2, pulse -> {
        });
        var fallen = actor(Team.HEROES, 1, 1)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(3));
        var back = actor(Team.HEROES, 1, 1)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(3));
        var first = plant(def, fallen);
        var second = plant(def, back);
        run(0.25f);
        assertFalse(world.contains(first));
        assertTrue(world.contains(second));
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
    void healingLeavesTotemsAlone() {
        var totem = plant(totem(10, 1, 2, new HealAllies(5)), actor(Team.HEROES, 1, 1));
        run(2);
        assertEquals(40, health(totem), 1e-4, "only worn down");
        assertFalse(totem.hasComponent(HealsTakenComponent.class));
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
        return e.addComponent(EffectsComponent.class, new EffectsComponent());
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
    void aMobGoesForTheNearestTotemAndDestroysIt() {
        world.addSystem(new ChaseSystem(NavGrid.of(LEVEL)))
            .addSystem(new StrikeSystem(new SplittableRandom(1), hits))
            .addSystem(new PhysicsSystem(LEVEL))
            .addSystem(new HitReactionSystem(LEVEL));
        var owner = actor(Team.HEROES, 9, 1);
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 2, 1);
        var totem = TotemSpawner.spawn(world, totem(60, 1, 2, pulse -> {
        }), owner, "test", TotemBoost.NONE, 5, 1, Level.FLOOR_H);

        assertTrue(ticksStanding(totem) < 30 * Network.TICK_RATE, "destroyed long before it wears out");
        assertTrue(totem.hasComponent(HitsTakenComponent.class));
        assertTrue(orc.getComponent(TransformComponent.class).orElseThrow().pos.x > 3, "walked up to it");
        assertEquals(100, health(owner), "the hero farther away is left alone");
    }
}
