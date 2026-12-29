package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.AttackInputSystem;
import io.github.asdru22.fridium.systems.combat.FollowUpSystem;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import org.junit.jupiter.api.Test;

import java.util.List;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class HitResolverTest {
    private static final Level LEVEL = Level.parse(
        "........",
        "........",
        "........",
        "P.......");
    private static final float AIR = Level.FLOOR_H + 0.5f;
    private static final Hit TEN = new Hit(10, false, Hit.Kind.RANGED);

    private final SplittableRandom rng = new SplittableRandom(1);
    private final HitResolver hits = new HitResolver(rng);
    private final World world = new World();

    private Entity actor(Team team, float f, float g) {
        var e = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100));
        if (team != null) e.addComponent(TeamComponent.class, new TeamComponent(team));
        return e;
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private Entity arrow(ProjectileDef def, Entity shooter, float f, float g) {
        return ProjectileSpawner.spawn(world, def, shooter, new Vector3(f, g, AIR), new Vector3(), new Vector2(1, 0), 0,
            TEN);
    }

    @Test
    void foesCanBeHitButAlliesSelfAndTheDeadCannot() {
        var hero = actor(Team.HEROES, 1, 1);
        var ally = actor(Team.HEROES, 2, 1);
        var monster = actor(Team.MONSTERS, 3, 1);
        var teamless = actor(null, 4, 1);
        assertTrue(hits.canHit(hero, monster));
        assertTrue(hits.canHit(monster, hero));
        assertFalse(hits.canHit(hero, ally));
        assertFalse(hits.canHit(hero, hero));
        assertTrue(hits.canHit(hero, teamless), "an entity without a team is hostile to all");
        assertTrue(hits.canHit(teamless, hero));

        monster.getComponent(HealthComponent.class).orElseThrow().hurt(1000);
        assertFalse(hits.canHit(hero, monster));
    }

    @Test
    void theRecordHearsDamageDealtByAPlayerAndTakenByAHeroCappedAtTheHealthLeft() {
        double[] dealt = {0}, taken = {0};
        var recorded = new HitResolver(new SplittableRandom(1), new CombatRecord() {
            @Override
            public void damageDealt(int connection, double amount) {
                assertEquals(1, connection);
                dealt[0] += amount;
            }

            @Override
            public void damageTaken(int connection, double amount) {
                assertEquals(2, connection);
                taken[0] += amount;
            }
        });
        var hero = actor(Team.HEROES, 1, 1)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1));
        var other = actor(Team.MONSTERS, 2, 1)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(2));
        recorded.land(hero, other, new Hit(40, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        other.removeComponent(InvulnerableComponent.class);
        recorded.land(hero, other, new Hit(500, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        assertEquals(100, dealt[0], 1e-9);
        assertEquals(100, taken[0], 1e-9);
    }

    @Test
    void landReducesByDefenseGrantsIFramesAndRecordsTheHit() {
        var hero = actor(Team.HEROES, 1, 1);
        var monster = actor(Team.MONSTERS, 2, 1)
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DEFENSE, 100));
        hits.land(hero, monster, new Hit(20, true, Hit.Kind.MELEE), new Vector2(1, 0), 0);

        assertEquals(90, health(monster), 1e-9);
        assertTrue(Combat.invulnerable(monster, hero));
        assertFalse(hits.canHit(hero, monster), "invulnerable right after a hit");
        var recorded = monster.getComponent(HitsTakenComponent.class).orElseThrow().hits.first().hit();
        assertEquals(10, recorded.amount(), 1e-9);
        assertTrue(recorded.crit());
    }

    @Test
    void dodgeDealsNoDamageOrKnockbackButGrantsIFrames() {
        var hero = actor(Team.HEROES, 1, 1);
        var monster = actor(Team.MONSTERS, 2, 1)
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DODGE_CHANCE, 1));
        hits.land(hero, monster, TEN, new Vector2(1, 0), 1);

        assertEquals(100, health(monster), 1e-9);
        assertTrue(Combat.invulnerable(monster, hero));
        assertFalse(monster.hasComponent(io.github.asdru22.fridium.components.physics.KnockbackComponent.class));
        var recorded = monster.getComponent(HitsTakenComponent.class).orElseThrow().hits.first().hit();
        assertEquals(Hit.Result.DODGED, recorded.result());
        assertEquals(0, recorded.amount(), 1e-9);
    }

    @Test
    void aMobHitByOneHeroCanStillBeHitByAnother() {
        var hero = actor(Team.HEROES, 1, 1);
        var friend = actor(Team.HEROES, 1, 2);
        var monster = actor(Team.MONSTERS, 2, 1);
        hits.land(hero, monster, TEN, new Vector2(1, 0), 0);
        assertFalse(hits.canHit(hero, monster));
        assertTrue(hits.canHit(friend, monster));

        monster.getComponent(InvulnerableComponent.class).orElseThrow().tick(Combat.INVULNERABILITY);
        assertTrue(hits.canHit(hero, monster), "its frames are over");
    }

    @Test
    void aHeroHitByOneMobIsSafeFromEveryOther() {
        var hero = actor(Team.HEROES, 1, 1);
        var monster = actor(Team.MONSTERS, 2, 1);
        var other = actor(Team.MONSTERS, 1, 2);
        hits.land(monster, hero, TEN, new Vector2(1, 0), 0);
        assertFalse(hits.canHit(monster, hero));
        assertFalse(hits.canHit(other, hero));
    }

    private static Entity withPerks(Entity e, Perk... perks) {
        return e.addComponent(PerksComponent.class, new PerksComponent(List.of(perks)));
    }

    @Test
    void healOnHitHealsTheAttackerWhenItsHitLands() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new HealOnHit(3));
        var monster = actor(Team.MONSTERS, 2, 1);
        hero.getComponent(HealthComponent.class).orElseThrow().hurt(10);
        hits.land(hero, monster, TEN, new Vector2(1, 0), 0);
        assertEquals(93, health(hero), 1e-9);
    }

    @Test
    void thornsHurtTheAttackerBack() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new Thorns(4));
        var monster = actor(Team.MONSTERS, 2, 1);
        hits.land(monster, hero, TEN, new Vector2(1, 0), 0);
        assertEquals(90, health(hero), 1e-9);
        assertEquals(96, health(monster), 1e-9);
    }

    @Test
    void thornsDoNotShieldTheAttackerFromTheNextRealHit() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new Thorns(4));
        var monster = actor(Team.MONSTERS, 2, 1);
        hits.land(monster, hero, TEN, new Vector2(1, 0), 0);
        assertTrue(hits.canHit(hero, monster));
    }

    @Test
    void twoThornyFoesStopAfterOneHitBack() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new Thorns(4));
        var monster = withPerks(actor(Team.MONSTERS, 2, 1), new Thorns(4));
        hits.land(monster, hero, TEN, new Vector2(1, 0), 0);
        assertEquals(90, health(hero), 1e-9);
        assertEquals(96, health(monster), 1e-9);
    }

    @Test
    void twoThornyFoesStopAfterOneHitBackWhenTheHeroHitsFirst() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new Thorns(4));
        var monster = withPerks(actor(Team.MONSTERS, 2, 1), new Thorns(4));
        hits.land(hero, monster, TEN, new Vector2(1, 0), 0);
        assertEquals(90, health(monster), 1e-9);
        assertEquals(96, health(hero), 1e-9);
    }

    @Test
    void aDodgedHitRunsNoPerks() {
        var hero = withPerks(actor(Team.HEROES, 1, 1), new HealOnHit(3));
        var monster = withPerks(actor(Team.MONSTERS, 2, 1)
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DODGE_CHANCE, 1)), new Thorns(4));
        hero.getComponent(HealthComponent.class).orElseThrow().hurt(10);
        hits.land(hero, monster, TEN, new Vector2(1, 0), 0);
        assertEquals(90, health(hero), 1e-9);
    }

    @Test
    void onKillRunsOnlyOnTheKillingHit() {
        int[] kills = {0};
        var hero = withPerks(actor(Team.HEROES, 1, 1), new Perk() {
            @Override
            public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
                kills[0]++;
            }
        });
        var monster = actor(Team.MONSTERS, 2, 1);
        hits.land(hero, monster, TEN, new Vector2(1, 0), 0);
        assertEquals(0, kills[0]);
        monster.getComponent(InvulnerableComponent.class).orElseThrow().tick(1000);
        hits.land(hero, monster, new Hit(1000, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        assertEquals(1, kills[0]);
    }

    @Test
    void arrowFliesThroughAnAllyAndHitsAFoe() {
        world.addSystem(new ProjectileSystem(rng, LEVEL, hits));
        var shooter = actor(Team.HEROES, 1.5f, 1.5f);
        var ally = actor(Team.HEROES, 3.5f, 1.5f);
        var monster = actor(Team.MONSTERS, 5.5f, 1.5f);
        var arrow = arrow(Projectiles.ARROW, shooter, 3.5f, 1.5f);

        world.update(0.01f);
        assertEquals(100, health(ally), 1e-9);
        assertTrue(world.contains(arrow), "it flies on");

        arrow.getComponent(TransformComponent.class).orElseThrow().pos.set(5.5f, 1.5f, AIR);
        world.update(0.01f);
        assertEquals(90, health(monster), 1e-9);
        assertFalse(world.contains(arrow));
    }

    @Test
    void splashSkipsAlliesAndStillHitsFoes() {
        world.addSystem(new ProjectileSystem(rng, LEVEL, hits));
        var bomb = ProjectileDef.of(ProjectileStyle.ARROW).splash(2);
        var shooter = actor(Team.HEROES, 1.5f, 1.5f);
        var struck = actor(Team.MONSTERS, 4.5f, 1.5f);
        var nearbyFoe = actor(Team.MONSTERS, 5.5f, 1.5f);
        var nearbyAlly = actor(Team.HEROES, 4.5f, 2.5f);
        arrow(bomb, shooter, 4.5f, 1.5f);

        world.update(0.01f);
        assertEquals(90, health(struck), 1e-9);
        assertEquals(90, health(nearbyFoe), 1e-9);
        assertEquals(100, health(nearbyAlly), 1e-9);
    }

    @Test
    void swordArcSkipsAnAllyAndHitsAFoe() {
        world.addSystem(new AttackInputSystem(rng, hits));
        var paladin = Hero.spawn(world, Heroes.PALADIN, 3.5f, 3.5f,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), 0), Presets.MAXED.startFor(HeroClass.PALADIN).newInventory());
        // Both stand in the arc, straight along the default aim.
        var ally = actor(Team.HEROES, 3.5f, 2.9f);
        var monster = actor(Team.MONSTERS, 3.6f, 2.8f);
        paladin.getComponent(MeleeAttackComponent.class).orElseThrow().clock.pressed = true;

        world.update(0.01f);
        assertEquals(100, health(ally), 1e-9);
        assertTrue(health(monster) < 100);
    }

    @Test
    void monstersTargetTheNearestFoeNotTheNearestAlly() {
        var monster = actor(Team.MONSTERS, 1, 1);
        actor(Team.MONSTERS, 1.2f, 1);
        var hero = actor(Team.HEROES, 5, 1);
        var targeting = new Targeting();
        targeting.refresh(world);

        var pos = monster.getComponent(TransformComponent.class).orElseThrow().pos;
        assertSame(hero, targeting.nearestHostile(monster, pos).entity());
        assertSame(monster, targeting.nearestHostile(hero, new Vector3(1.1f, 1, 0)).entity());
    }

    @Test
    void theDummyNeverDiesAndRefillsWhenLeftAlone() {
        var attacker = actor(Team.HEROES, 1, 1);
        var dummy = EnemySpawner.spawn(world, Enemies.DUMMY, 2, 1);
        var health = dummy.getComponent(HealthComponent.class).orElseThrow();

        hits.land(attacker, dummy, new Hit(1e6, false, Hit.Kind.MELEE), new Vector2(1, 0), 1);
        assertEquals(1, health.current());
        assertFalse(dummy.hasComponent(KnockbackComponent.class));

        var reactions = new HitReactionSystem(LEVEL);
        reactions.update(world, 2.9f);
        assertEquals(1, health.current());
        reactions.update(world, 0.2f);
        assertEquals(health.max(), health.current());
        assertFalse(dummy.hasComponent(LootComponent.class));
        assertEquals(0, Enemies.DUMMY.xp().max());
    }

    @Test
    void aFollowUpIgnoresInvulnerabilityAndGrantsNone() {
        var attacker = actor(Team.HEROES, 1, 1);
        var target = actor(Team.MONSTERS, 2, 1);
        var health = target.getComponent(HealthComponent.class).orElseThrow();
        double before = health.current();
        hits.followUp(attacker, target, TEN, new Vector2(1, 0), 0);
        assertFalse(Combat.invulnerable(target, attacker), "a follow-up grants no frames");

        hits.land(attacker, target, TEN, new Vector2(1, 0), 0);
        assertFalse(hits.canHit(attacker, target));
        assertTrue(hits.canFollowUp(attacker, target));
        hits.followUp(attacker, target, TEN, new Vector2(1, 0), 0);
        assertEquals(before - 30, health.current(), 1e-6);
    }

    @Test
    void aComboStrikesItsTargetsAgainForEachShareThroughTheirFrames() {
        world.addSystem(new AttackInputSystem(rng, hits)).addSystem(new FollowUpSystem(rng, hits));
        var weapon = ItemDef.builder("test_daggers")
            .sprite(Sprites.MISSING_ITEM)
            .type(ItemType.DAGGERS)
            .rarity(Rarity.COMMON)
            .melee(new AttackShape.Arc(90), Combo.of(0.1f, 100, 50, 25))
            .value(0)
            .build();
        var attacker = actor(Team.HEROES, 3.5f, 3.5f)
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DAMAGE, 10).with(Stat.ATTACK_SPEED, 1)
                .with(Stat.RANGE, 2))
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(MeleeAttackComponent.class, new MeleeAttackComponent(weapon));
        var monster = actor(Team.MONSTERS, 3.5f, 3f);
        attacker.getComponent(MeleeAttackComponent.class).orElseThrow().clock.pressed = true;

        world.update(0.01f);
        assertEquals(90, health(monster), 1e-9);
        assertTrue(Combat.invulnerable(monster, attacker), "the first strike grants frames");
        world.update(0.05f);
        assertEquals(90, health(monster), 1e-9, "the next strike waits for the interval");
        world.update(0.05f);
        assertEquals(85, health(monster), 1e-6);
        world.update(0.1f);
        assertEquals(82.5, health(monster), 1e-6);
        world.update(0.1f);
        assertEquals(82.5, health(monster), 1e-6, "three strikes, no more");
    }

    @Test
    void aComboOfSeveralStrikesNeedsTimeBetweenThem() {
        assertThrows(IllegalArgumentException.class, () -> Combo.of(0, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> Combo.of(0.1f));
        assertEquals(1, Combo.SINGLE.strikes());
    }
}
