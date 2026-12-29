package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.perks.Ignite;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.components.combat.BurningComponent;
import io.github.asdru22.fridium.components.combat.DamageLedgerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.asdru22.fridium.content.items.WeaponArena.health;
import static io.github.asdru22.fridium.content.items.WeaponArena.hitsTaken;
import static io.github.asdru22.fridium.content.items.WeaponArena.stats;
import static org.junit.jupiter.api.Assertions.*;

/**
 * The Ember Staff's explosion, and the burn it sets.
 */
class EmberStaffTest {
    private static final double BURN = 9;

    private final double[] dealt = new double[1];
    private final WeaponArena arena = new WeaponArena(HeroClass.MAGE, MageWeapons.EMBER_STAFF, 1, 1, new CombatRecord() {
        @Override
        public void damageDealt(int connection, double amount) {
            assertEquals(WeaponArena.PLAYER, connection);
            dealt[0] += amount;
        }
    });

    EmberStaffTest() {
        arena.noCrits();
    }

    private double damage() {
        return stats(arena.hero).damage(false).orElseThrow();
    }

    /**
     * Lands one weapon hit of {@code damage} on {@code target}, as the staff does.
     */
    private void strike(Entity target, double damage) {
        arena.hits.followUp(arena.hero, target, new Hit(damage, false, Hit.Kind.MAGIC).byWeapon(), new Vector2(1, 0), 0);
    }

    private static boolean burning(Entity e) {
        return e.hasComponent(BurningComponent.class)
            && e.getComponent(EffectsComponent.class).orElseThrow().power(Effects.BURNING) > 0;
    }

    @Test
    void explodesAndEveryoneHitBurnsForAllOfIt() {
        var hit = arena.foe(3, 0, 1000);
        var beside = arena.foe(3, 0.8f, 1000);
        var away = arena.foe(3, 2, 1000);
        arena.click();
        arena.pass(5);
        assertEquals(1000 - damage() - BURN, health(hit), 1e-6);
        assertEquals(1000 - damage() - BURN, health(beside), 1e-6);
        assertEquals(1000, health(away));
        assertFalse(burning(hit));
        assertEquals(0, hit.getComponent(EffectsComponent.class).orElseThrow().power(Effects.BURNING));
        assertEquals(2 * (damage() + BURN), dealt[0], 1e-6, "its player's statistics count the burn");
        assertEquals(damage() + BURN, hit.getComponent(DamageLedgerComponent.class).orElseThrow()
            .damageBy(WeaponArena.PLAYER), 1e-6, "and so does its share of the xp");
    }

    @Test
    void theBurnTakesThreeSecondsInSixPartsAndGrowsWithTheLevel() {
        arena.equip(ItemInstance.plain(MageWeapons.EMBER_STAFF, 3));
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        double part = BURN * 1.08 * 1.08 / 6;
        for (int i = 1; i <= 6; i++) {
            assertTrue(burning(foe));
            arena.pass(0.5 + (i == 1 ? 0.02 : 0));
            assertEquals(999 - i * part, health(foe), 1e-6);
        }
        assertFalse(burning(foe));
        arena.pass(2);
        assertEquals(999 - 6 * part, health(foe), 1e-6);
    }

    @Test
    void hittingAgainRenewsItAndDoesNotStack() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        arena.pass(1.02);
        strike(foe, 1);
        strike(foe, 1);
        assertEquals(997 - 2 * BURN / 6, health(foe), 1e-6);
        arena.pass(5);
        assertEquals(997 - 8 * BURN / 6, health(foe), 1e-6, "two parts, then six more");
    }

    @Test
    void whoDodgesOrBlocksOrIsHitByAnAbilityDoesNotBurn() {
        var foe = arena.foe(1, 0, 1000);
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        strike(foe, 1);
        assertFalse(burning(foe));
        var blocker = WeaponArena.blocking(arena.foe(1, 1, 1000));
        strike(blocker, 1);
        assertFalse(burning(blocker));
        stats(foe).with(Stat.DODGE_CHANCE, 0);
        arena.hits.land(arena.hero, foe, new Hit(1, false, Hit.Kind.MAGIC), new Vector2(1, 0), 0);
        assertFalse(burning(foe));
    }

    @Test
    void theBurnIsNoHit() {
        var calls = new ArrayList<String>();
        var watch = new Perk() {
            @Override
            public Hit outgoing(Entity self, Entity target, Hit hit) {
                calls.add("outgoing");
                return hit;
            }

            @Override
            public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
                calls.add("onHit");
            }

            @Override
            public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
                calls.add("onHurt");
            }
        };
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        arena.hero.getComponent(PerksComponent.class).orElseThrow().add("watch", watch);
        foe.addComponent(PerksComponent.class, new PerksComponent(List.of(watch)));
        foe.removeComponents(KnockbackComponent.class);
        // Neither helps against fire that burns already.
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        arena.hits.land(foe, foe, new Hit(0, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        calls.clear();
        arena.pass(3.1);
        assertEquals(999 - BURN, health(foe), 1e-6);
        assertEquals(List.of(), calls);
        assertFalse(foe.hasComponent(KnockbackComponent.class));
        assertTrue(arena.hits.canHit(arena.hero, foe), "no invulnerability frames");
    }

    @Test
    void invulnerabilityFramesDoNotHoldTheFireUp() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        for (int i = 0; i < 186; i++) {
            // Someone else keeps hitting it for nothing.
            arena.hits.land(arena.hero, foe, new Hit(0, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
            arena.pass(WeaponArena.TICK);
        }
        assertTrue(foe.hasComponent(InvulnerableComponent.class));
        assertEquals(999 - BURN, health(foe), 1e-6);
    }

    @Test
    void defenseHelpsAgainstIt() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        stats(foe).with(Stat.DAMAGE_TAKEN, -50);
        arena.pass(3.1);
        assertEquals(999 - BURN / 2, health(foe), 1e-6);
    }

    @Test
    void aKillByTheFireCountsForWhoSetItButNotAsOneOfTheWeapon() {
        var kills = new ArrayList<Boolean>();
        var weapon = new int[1];
        var count = new Perk() {
            @Override
            public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
                kills.add(killing.weapon());
            }
        };
        arena.hero.getComponent(PerksComponent.class).orElseThrow().add("count", count);
        arena.hero.getComponent(PerksComponent.class).orElseThrow().add("weapon", new WeaponHits(new Perk() {
            @Override
            public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
                weapon[0]++;
            }
        }));
        var foe = arena.foe(1, 0, 3);
        strike(foe, 1);
        arena.pass(3.5);
        assertFalse(Combat.alive(foe));
        assertEquals(List.of(false), kills, "once");
        assertEquals(0, weapon[0]);
        assertFalse(burning(foe), "death puts it out");
        assertEquals(3, dealt[0], 1e-9, "only the health it had");
    }

    @Test
    void itBurnsOnWhenItsCasterDiesOrTakesAnotherWeapon() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        arena.equip(ItemInstance.plain(MageWeapons.CROOKED_STAFF));
        arena.hero.getComponent(HealthComponent.class).orElseThrow().set(0);
        arena.world.despawn(arena.hero);
        arena.pass(3.1);
        assertEquals(999 - BURN, health(foe), 1e-6);
        assertEquals(1 + BURN, dealt[0], 1e-6);
    }

    @Test
    void theUnkillableSurviveIt() {
        var dummy = arena.foe(1, 0, 5).addComponent(UnkillableComponent.class, new UnkillableComponent(3));
        strike(dummy, 1);
        arena.pass(3.1);
        assertTrue(Combat.alive(dummy));
    }

    /**
     * Else a strong staff would light a fire that a weak one, taken in hand after, keeps going.
     */
    @Test
    void aWeakerFireDoesNotMakeAStrongerOneLast() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        arena.pass(1.02);
        new Ignite(3).onHit(arena.hits, arena.hero, foe, new Hit(1, false, Hit.Kind.MAGIC).byWeapon());
        arena.pass(5);
        // Two of six parts burnt before, the four left stay, then two weak ones.
        assertEquals(999 - BURN - 2 * 3 / 6.0, health(foe), 1e-6);
    }

    @Test
    void theStrongerOfTwoFiresWins() {
        var foe = arena.foe(1, 0, 1000);
        strike(foe, 1);
        new Ignite(1).onHit(arena.hits, arena.hero, foe, new Hit(1, false, Hit.Kind.MAGIC).byWeapon());
        arena.pass(3.1);
        assertEquals(999 - BURN, health(foe), 1e-6);
    }
}
