package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.AftermathComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.AftermathSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the perks of the enchantments do as hits land.
 */
class EnchantmentPerksTest {
    private static final Level FLAT = flat();

    private final World world = new World();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Entity monster = actor(Team.MONSTERS);

    private static Level flat() {
        var b = Level.builder(12, 12);
        for (int f = 0; f < 12; f++) for (int g = 0; g < 12; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.build();
    }

    private Entity actor(Team team, Perk... perks) {
        return world.spawn()
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MOVE_SPEED, 4))
            .addComponent(PerksComponent.class, new PerksComponent(List.of(perks)));
    }

    private Entity hero(Perk... perks) {
        return actor(Team.HEROES, perks)
            .addComponent(ManaComponent.class, new ManaComponent(50))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(CooldownsComponent.class, new CooldownsComponent());
    }

    private void land(Entity attacker, Entity target, double damage) {
        hits.land(attacker, target, new Hit(damage, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    @Test
    void ambushHurtsOnlyAnUnhurtFoeMore() {
        var hero = hero(new Ambush(30));
        land(hero, monster, 10);
        assertEquals(87, health(monster).current(), 1e-9);
        land(hero, monster, 10);
        assertEquals(77, health(monster).current(), 1e-9);
    }

    @Test
    void finisherHurtsOnlyABadlyHurtFoeMore() {
        var hero = hero(new Finisher(50));
        land(hero, monster, 10);
        assertEquals(90, health(monster).current(), 1e-9);
        health(monster).set(35);
        land(hero, monster, 10);
        assertEquals(25, health(monster).current(), 1e-9, "35% is not below");
        land(hero, monster, 10);
        assertEquals(10, health(monster).current(), 1e-9);
    }

    private Entity at(Entity e, float f, float g) {
        return e.addComponent(TransformComponent.class, new TransformComponent(f, g, 1));
    }

    /**
     * An actor that faces +f.
     */
    private Entity facing(Entity e) {
        e.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.values()[0]));
        e.getComponent(FacingComponent.class).orElseThrow().faceWorld(new Vector2(1, 0));
        return e;
    }

    private static Vector2 pushed(Entity e) {
        var pos = new Vector3(5, 5, 1);
        e.getComponent(KnockbackComponent.class).orElseThrow().step(pos, HitboxComponent.of(e), 10, FLAT);
        return new Vector2(pos.x - 5, pos.y - 5);
    }

    /**
     * Lands a hit of the attacker's weapon, whatever hit the target just before.
     */
    private void strike(Entity attacker, Entity target, double damage) {
        hits.followUp(attacker, target, new Hit(damage, false, Hit.Kind.MELEE).byWeapon(), new Vector2(1, 0), 0);
    }

    @Test
    void onlyAnAttackIsAHitOfTheWeapon() {
        var hero = hero().addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE));
        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.DAMAGE, 10);
        assertTrue(Combat.attack(hero, new SplittableRandom(1)).orElseThrow().scaled(0.5).weapon());
        assertFalse(Combat.abilityHit(hero, 10).weapon());
    }

    @Test
    void enchantmentsOfWeaponsLeaveOtherHitsAlone() {
        var hero = hero(perk(Enchantments.AMBUSH, 1), perk(Enchantments.LEECH, 3), perk(Enchantments.OVERKILL, 3));
        health(hero).set(50);
        land(hero, monster, 10);
        assertEquals(90, health(monster).current(), 1e-9);
        land(hero, monster, 1000);
        assertEquals(50, health(hero).current(), 1e-9);
        assertFalse(monster.hasComponent(AftermathComponent.class));

        var other = actor(Team.MONSTERS);
        strike(hero, other, 10);
        assertEquals(87, health(other).current(), 1e-9);
        assertEquals(53, health(hero).current(), 1e-9);
    }

    @Test
    void riposteStrengthensOnlyTheNextWeaponHitAfterBeingHurt() {
        var hero = hero(perk(Enchantments.RIPOSTE, 2));
        strike(hero, monster, 10);
        assertEquals(90, health(monster).current(), 1e-9);
        land(monster, hero, 1);
        land(hero, monster, 10);
        assertEquals(80, health(monster).current(), 1e-9, "an ability neither gets nor uses it");
        strike(hero, monster, 10);
        assertEquals(66, health(monster).current(), 1e-9);
        strike(hero, monster, 10);
        assertEquals(56, health(monster).current(), 1e-9);
    }

    @Test
    void riposteWaitsThreeSecondsAndADodgeDoesNotUseItUp() {
        var hero = hero(perk(Enchantments.RIPOSTE, 1));
        var effects = hero.getComponent(EffectsComponent.class).orElseThrow();
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        land(monster, hero, 1);
        var dodger = actor(Team.MONSTERS);
        dodger.getComponent(StatsComponent.class).orElseThrow().with(Stat.DODGE_CHANCE, 1);
        strike(hero, dodger, 10);
        assertEquals(100, health(dodger).current(), 1e-9);
        effects.tick(stats, 2.9f);
        assertTrue(effects.has(Effects.RIPOSTE));
        effects.tick(stats, 0.2f);
        strike(hero, monster, 10);
        assertEquals(90, health(monster).current(), 1e-9);
    }

    @Test
    void skewerHurtsOnlyFarFoesMore() {
        var hero = at(hero(perk(Enchantments.SKEWER, 2)), 1, 1);
        strike(hero, at(monster, 3, 1), 10);
        assertEquals(90, health(monster).current(), 1e-9, "2 tiles are not over 2");
        strike(hero, at(monster, 3.1f, 1), 10);
        assertEquals(77, health(monster).current(), 1e-9);
    }

    @Test
    void backstabHurtsOnlyFromBehindMore() {
        var hero = at(hero(perk(Enchantments.BACKSTAB, 1)), 1, 1);
        strike(hero, facing(at(monster, 2, 1)), 10);
        assertEquals(88, health(monster).current(), 1e-9);
        strike(hero, at(monster, 0, 1), 10);
        assertEquals(78, health(monster).current(), 1e-9, "it looks at the hero");
    }

    @Test
    void gravityPullsFoesNearTheTargetOnceASecondButNoBoss() {
        world.addSystem(new AftermathSystem(hits));
        var hero = at(hero(perk(Enchantments.GRAVITY, 1)), 5, 5.5f);
        at(monster, 5, 5);
        var near = at(actor(Team.MONSTERS), 6.4f, 5);
        var close = at(actor(Team.MONSTERS), 5, 5.2f);
        var far = at(actor(Team.MONSTERS), 6.9f, 5);
        var boss = at(actor(Team.MONSTERS), 4, 5).addComponent(ImmovableComponent.class, new ImmovableComponent());
        strike(hero, monster, 1);
        world.update(0.01f);
        assertTrue(pushed(near).epsilonEquals(-0.5f, 0, 0.01f));
        assertTrue(pushed(close).epsilonEquals(0, -0.2f, 0.01f), "not past the target");
        for (var e : List.of(far, boss, hero, monster)) assertFalse(e.hasComponent(KnockbackComponent.class));

        near.removeComponent(KnockbackComponent.class);
        strike(hero, monster, 1);
        world.update(0.01f);
        assertFalse(near.hasComponent(KnockbackComponent.class), "too soon");
        hero.getComponent(CooldownsComponent.class).orElseThrow().cooldowns.tick(1.01f);
        strike(hero, monster, 1);
        world.update(0.01f);
        assertTrue(near.hasComponent(KnockbackComponent.class));
    }

    @Test
    void overkillPassesTheExcessOnToFoesNearbyAndNoFurther() {
        world.addSystem(new AftermathSystem(hits));
        var hero = at(hero(perk(Enchantments.OVERKILL, 2)), 5, 5);
        at(monster, 5, 5);
        // Just hit by the same splash, so it is still invulnerable.
        var near = at(actor(Team.MONSTERS), 6.5f, 5);
        land(hero, near, 1);
        var weak = at(actor(Team.MONSTERS), 5, 6.5f);
        health(weak).set(1);
        var behindWeak = at(actor(Team.MONSTERS), 5, 8);
        strike(hero, monster, 120);
        world.update(0.01f);
        world.update(0.01f);
        assertEquals(99 - 14, health(near).current(), 1e-9);
        assertTrue(health(weak).isDead());
        assertEquals(100, health(behindWeak).current(), 1e-9, "it does not set off itself");
        assertEquals(100, health(hero).current(), 1e-9);
    }

    private static Perk perk(EnchantmentDef enchantment, int level) {
        return enchantment.perks(level, 1).getFirst();
    }

    @Test
    void siphonGivesManaForAKillOnly() {
        var hero = hero(new ManaOnKill(4));
        var mana = hero.getComponent(ManaComponent.class).orElseThrow();
        mana.set(10);
        land(hero, monster, 10);
        assertEquals(10, mana.current(), 1e-9);
        land(hero, monster, 1000);
        assertEquals(14, mana.current(), 1e-9);
        mana.set(48);
        land(hero, actor(Team.MONSTERS), 1000);
        assertEquals(50, mana.current(), 1e-9, "not above the maximum");
    }

    @Test
    void lastStandSavesOnceUntilItsCooldownIsOver() {
        var hero = hero(new LastStand(60, 20));
        land(monster, hero, 1000);
        assertEquals(1, health(hero).current(), 1e-9);
        assertEquals(20, hero.getComponent(AbsorbComponent.class).orElseThrow().amount, 1e-9);
        land(monster, hero, 15);
        assertEquals(1, health(hero).current(), 1e-9, "the shield takes it");

        var cooldowns = hero.getComponent(CooldownsComponent.class).orElseThrow().cooldowns;
        cooldowns.tick(59);
        health(hero).set(50);
        // Worn anew, as after taking the item off and on, or on another item.
        hero.getComponent(PerksComponent.class).orElseThrow().wear(List.of(new LastStand(60, 20)));
        hero.removeComponent(AbsorbComponent.class);
        cooldowns.tick(2);
        land(monster, hero, 1000);
        assertEquals(1, health(hero).current(), 1e-9, "ready again");
        hero.removeComponent(AbsorbComponent.class);
        land(monster, hero, 1000);
        assertTrue(health(hero).isDead(), "not twice");
    }

    @Test
    void getawayMakesItsWearerFasterForAMomentAndDoesNotStack() {
        var hero = hero(new Getaway(1), new Getaway(3), new Getaway(1));
        var stats = hero.getComponent(StatsComponent.class).orElseThrow();
        var effects = hero.getComponent(EffectsComponent.class).orElseThrow();
        land(monster, hero, 1);
        assertEquals(4 * 1.45, stats.value(Stat.MOVE_SPEED), 1e-9, "the strongest counts");
        assertEquals(List.of(Effects.GETAWAY), effects.active().stream().map(a -> a.def).toList());
        effects.tick(stats, 2.1f);
        assertEquals(4, stats.value(Stat.MOVE_SPEED), 1e-9);
    }
}
