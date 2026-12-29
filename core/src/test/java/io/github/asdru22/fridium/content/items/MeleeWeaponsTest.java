package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.perks.SwingAgain;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.asdru22.fridium.content.items.WeaponArena.health;
import static io.github.asdru22.fridium.content.items.WeaponArena.hitsTaken;
import static io.github.asdru22.fridium.content.items.WeaponArena.stats;
import static org.junit.jupiter.api.Assertions.*;

/**
 * What is special about the weapons of paladins and rouges. Numbers are relative to those the items define, so tuning
 * them breaks nothing here.
 */
class MeleeWeaponsTest {
    private static WeaponArena arena(HeroClass hero, ItemDef weapon) {
        var arena = new WeaponArena(hero, weapon);
        arena.noCrits();
        return arena;
    }

    private static double damage(WeaponArena arena) {
        return stats(arena.hero).damage(false).orElseThrow();
    }

    private static void ability(WeaponArena arena, Entity target, double damage) {
        arena.hits.land(arena.hero, target, new Hit(damage, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
    }

    @Test
    void aKillWithTheWarAxeMakesTheNextSwingReadyAsSoonAsItCanHit() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.WAR_AXE);
        var tough = arena.foe(1, 0, 1000);
        arena.click();
        assertEquals(Combat.cooldown(arena.hero).orElseThrow(), arena.cooldown(), 1e-6, "no kill");
        arena.pass(3);

        var weak = arena.foe(0, 1, 1);
        arena.click();
        assertTrue(Combat.alive(tough));
        assertFalse(Combat.alive(weak));
        assertEquals(SwingAgain.WAIT, arena.cooldown(), 1e-6);
        assertEquals(SwingAgain.WAIT, Combat.clock(arena.hero).orElseThrow().wait, 1e-6,
            "what the client's bar is told");
        double before = health(tough);
        // Clicking away: no click is wasted on a foe that cannot be hit yet.
        int clicks = 0;
        for (; health(tough) == before && clicks < 60; clicks++) arena.click();
        assertEquals(before - damage(arena), health(tough), 1e-9);
        assertTrue(clicks <= 11, "ticks until the next swing: " + clicks);
    }

    @Test
    void aKillByAnythingElseDoesNotReadyTheWarAxe() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.WAR_AXE);
        arena.click();
        float wait = arena.cooldown();
        ability(arena, arena.foe(1, 0, 1), 10);
        assertEquals(wait, arena.cooldown());
    }

    private static final double COST = 4, HEAL = 10;

    @Test
    void eachSwingOfBloodOathCostsHealthWhetherItHitsOrNot() {
        double[] taken = new double[1], dealt = new double[1];
        var arena = new WeaponArena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH, 1, 1, new CombatRecord() {
            @Override
            public void damageTaken(int connection, double amount) {
                taken[0] += amount;
            }

            @Override
            public void damageDealt(int connection, double amount) {
                dealt[0] += amount;
            }
        });
        arena.noCrits();
        double max = health(arena.hero);
        boolean[] hurt = new boolean[1];
        arena.hero.getComponent(PerksComponent.class).orElseThrow().add("test", new Perk() {
            @Override
            public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
                hurt[0] = true;
            }
        });
        arena.click();
        assertEquals(max - COST, health(arena.hero), 1e-9);
        arena.click();
        assertEquals(max - COST, health(arena.hero), 1e-9, "no swing, no price");
        arena.pass(2);
        var foe = arena.foe(1, 0, 1000);
        arena.foe(0.5f, 0.5f, 1000);
        arena.click();
        assertEquals(max - 2 * COST, health(arena.hero), 1e-9, "once a swing, not once a foe");
        assertEquals(1000 - damage(arena), health(foe), 1e-9);
        assertEquals(0, hitsTaken(arena.hero).length, "it is no hit");
        assertFalse(hurt[0]);
        assertEquals(0, taken[0]);
        assertEquals(2 * damage(arena), dealt[0], 1e-9, "nor damage its player dealt");
    }

    @Test
    void thePriceOfBloodOathGrowsWithItsLevel() {
        var arena = new WeaponArena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH, 3, 1, CombatRecord.NONE);
        double max = health(arena.hero);
        arena.click();
        assertEquals(max - COST * 1.1 * 1.1, health(arena.hero), 1e-9);
    }

    @Test
    void bloodOathNeverKillsItsWielderButHitsHalfAsHardWhenItCannotPay() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH);
        var foe = arena.foe(1, 0, 1000);
        var health = arena.hero.getComponent(HealthComponent.class).orElseThrow();
        health.set(COST + 1);
        arena.click();
        assertEquals(1, health.current(), 1e-9, "just enough");
        assertEquals(1000 - damage(arena), health(foe), 1e-9);
        arena.pass(2);
        health.set(COST + 0.9);
        arena.click();
        assertEquals(COST + 0.9, health.current(), 1e-9);
        assertEquals(1000 - 1.5 * damage(arena), health(foe), 1e-9);
    }

    @Test
    void bloodOathIsFreeWhereTimeStandsStill() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH);
        arena.hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        var foe = arena.foe(1, 0, 1000);
        double max = health(arena.hero);
        arena.click();
        assertEquals(max, health(arena.hero), 1e-9);
        assertEquals(1000 - damage(arena), health(foe), 1e-9);
    }

    @Test
    void onlyKillsWithBloodOathItselfGiveHealthBack() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH);
        var health = arena.hero.getComponent(HealthComponent.class).orElseThrow();
        health.set(50);
        ability(arena, arena.foe(1, 0, 1), 10);
        assertEquals(50, health.current(), 1e-9);
        arena.foe(1, 0, 1);
        arena.foe(0.5f, 0.5f, 1);
        arena.click();
        assertEquals(50 - COST + 2 * HEAL, health.current(), 1e-9, "for each kill");
    }

    @Test
    void theStilettoReachesFartherThanDaggersButOnlyStraightAhead() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.STILETTO);
        var far = arena.foe(1.9f, 0, 100);
        var beside = arena.foe(1, 0.8f, 100);
        arena.click();
        assertEquals(100 - damage(arena), health(far), 1e-9);
        assertEquals(100, health(beside));
        arena.pass(0.9);
        assertEquals(100 - damage(arena), health(far), 1e-9, "one thrust");
        assertEquals(0.5, stats(new WeaponArena(HeroClass.ROUGE, RougeWeapons.STILETTO).hero).value(Stat.CRIT_CHANCE),
            1e-9);
    }

    @Test
    void theThirdBiteOfFangsAlwaysCrits() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.FANGS);
        var foe = arena.foe(1, 0, 1000);
        double plain = damage(arena), crit = stats(arena.hero).damage(true).orElseThrow();
        assertTrue(crit > plain);
        arena.click();
        arena.pass(1);
        assertArrayEquals(new double[]{0.7 * plain, 0.7 * plain, crit}, hitsTaken(foe), 1e-9);
        assertEquals(1000 - 1.4 * plain - crit, health(foe), 1e-9);
    }

    @Test
    void theThirdBiteCritsEvenIfTheOthersWereDodged() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.FANGS);
        var foe = arena.foe(1, 0, 1000);
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        arena.click();
        arena.pass(0.15);
        assertEquals(1000, health(foe));
        stats(foe).with(Stat.DODGE_CHANCE, 0);
        arena.pass(0.5);
        assertEquals(1000 - stats(arena.hero).damage(true).orElseThrow(), health(foe), 1e-9);
    }

    private static float stacks(WeaponArena arena) {
        return arena.hero.getComponent(EffectsComponent.class).orElseThrow().power(Effects.WHIRLING);
    }

    /**
     * Attacks as soon as it can.
     */
    private static void attack(WeaponArena arena) {
        while (arena.cooldown() > 0) arena.pass(WeaponArena.TICK);
        arena.click();
    }

    @Test
    void whirlBladesCutAllAroundAndEachAttackThatHitsMakesTheNextComeSooner() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        var before = arena.foe(1, 0, 1e6);
        var behind = arena.foe(-1, 0, 1e6);
        double speed = stats(arena.hero).value(Stat.ATTACK_SPEED);
        for (int hit = 1; hit <= 7; hit++) {
            attack(arena);
            assertEquals(Math.min(hit, 5), stacks(arena));
            // Already the wait after this attack, or the bar and the server would be one attack late.
            assertEquals(1 / (speed * (1 + 0.12 * Math.min(hit, 5))), arena.cooldown(), 1e-5);
            assertEquals(arena.cooldown(), Combat.clock(arena.hero).orElseThrow().wait, 1e-6);
        }
        assertEquals(1e6 - 7 * damage(arena), health(before), 1e-6);
        assertEquals(health(before), health(behind), 1e-6);
    }

    @Test
    void anAttackThatLandsOnNobodyEndsTheWhirl() {
        for (var why : new Stat[]{null, Stat.DODGE_CHANCE}) {
            var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
            var foe = arena.foe(1, 0, 1000);
            double slow = Combat.cooldown(arena.hero).orElseThrow();
            attack(arena);
            attack(arena);
            assertEquals(2, stacks(arena));
            if (why == null) arena.world.despawn(foe);
            else stats(foe).with(why, 1);
            attack(arena);
            assertEquals(0, stacks(arena));
            assertEquals(slow, arena.cooldown(), 1e-6);
        }
    }

    @Test
    void anAttackThatIsOnlyBlockedEndsTheWhirlToo() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        var foe = arena.foe(1, 0, 1000);
        attack(arena);
        double before = health(WeaponArena.blocking(foe));
        attack(arena);
        assertEquals(before, health(foe));
        assertEquals(0, stacks(arena));
    }

    @Test
    void killsOfAPetAreNotTheWeapons() {
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.WAR_AXE);
        var pet = arena.world.spawn()
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(FollowOwnerComponent.class, new FollowOwnerComponent(arena.hero, null, 1));
        arena.click();
        float wait = arena.cooldown();
        arena.hits.land(pet, arena.foe(1, 0, 1), new Hit(5, false, Hit.Kind.MELEE).byWeapon(), new Vector2(1, 0), 0);
        assertEquals(wait, arena.cooldown());
    }

    @Test
    void oneFoeThatTakesTheHitIsEnoughWhateverOthersDo() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        arena.foe(1, 0, 1000);
        stats(arena.foe(-1, 0, 1000)).with(Stat.DODGE_CHANCE, 1);
        attack(arena);
        assertEquals(1, stacks(arena));
    }

    @Test
    void theWhirlEndsTwoSecondsAfterTheLastAttack() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        arena.foe(1, 0, 1000);
        attack(arena);
        arena.pass(1.9);
        assertEquals(1, stacks(arena));
        arena.pass(0.2);
        assertEquals(0, stacks(arena));
    }

    @Test
    void anotherWeaponDoesNotKeepTheWhirl() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        arena.foe(1, 0, 1000);
        attack(arena);
        arena.equip(ItemInstance.plain(RougeWeapons.DAGGERS));
        double speed = 1.1;
        arena.click();
        assertEquals(0, stacks(arena));
        assertEquals(speed, stats(arena.hero).value(Stat.ATTACK_SPEED), 1e-9);
    }

    @Test
    void theWhirlDoesNotBuildUpWhereTimeStandsStill() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        arena.hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        arena.foe(1, 0, 1000);
        attack(arena);
        assertEquals(0, stacks(arena));
    }

    @Test
    void abilitiesNeitherBuildNorEndTheWhirl() {
        var arena = arena(HeroClass.ROUGE, RougeWeapons.WHIRL_BLADES);
        var foe = arena.foe(1, 0, 1000);
        attack(arena);
        ability(arena, foe, 1);
        assertEquals(1, stacks(arena));
    }

    @Test
    void theOthersAreAsThePlanSays() {
        assertEquals(List.of(), PaladinWeapons.DULL_SWORD.perks(1));
        assertEquals(List.of(), RougeWeapons.DAGGERS.perks(1));
        var arena = arena(HeroClass.PALADIN, PaladinWeapons.SPEAR);
        var far = arena.foe(2.9f, 0, 100);
        var beside = arena.foe(1, 0.9f, 100);
        arena.click();
        assertEquals(100 - damage(arena), health(far), 1e-9);
        assertEquals(100, health(beside));
    }
}
