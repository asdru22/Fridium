package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the perks of the enchantments do as hits land.
 */
class EnchantmentPerksTest {
    private final World world = new World();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Entity monster = actor(Team.MONSTERS);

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
