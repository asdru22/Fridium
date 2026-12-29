package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.BurningComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.Enchant;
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
 * An attack stays that of the weapon it started with: taking another in hand before it lands neither pays nor costs.
 */
class WeaponSwapTest {
    private static WeaponArena arena(HeroClass hero, ItemInstance weapon) {
        var arena = new WeaponArena(hero, weapon.def());
        arena.equip(weapon);
        arena.noCrits();
        return arena;
    }

    private static double damage(WeaponArena arena) {
        return stats(arena.hero).damage(false).orElseThrow();
    }

    private static void swapInFlight(ItemInstance shot, ItemInstance held) {
        var arena = arena(HeroClass.ARCHER, shot);
        var foe = arena.foe(4, 0, 10_000);
        double damage = damage(arena);
        arena.click();
        arena.equip(held);
        assertNotEquals(damage, damage(arena));
        arena.pass(1);
        assertArrayEquals(new double[]{damage}, hitsTaken(foe), 1e-9);
    }

    @Test
    void anArrowInFlightKeepsItsDamageWhicheverBowIsTaken() {
        var weak = ItemInstance.plain(ArcherWeapons.LONGBOW, 1);
        var strong = ItemInstance.plain(ArcherWeapons.SUNPIERCER, 12);
        swapInFlight(weak, strong);
        swapInFlight(strong, weak);
    }

    @Test
    void everyJumpOfARicochetArrowKeepsItToo() {
        var arena = arena(HeroClass.ARCHER, ItemInstance.plain(ArcherWeapons.RICOCHET_BOW));
        var first = arena.foe(3, 0, 10_000);
        var second = arena.foe(3, 2, 10_000);
        double damage = damage(arena);
        arena.click();
        while (health(first) == 10_000) arena.pass(WeaponArena.TICK);
        arena.equip(ItemInstance.plain(ArcherWeapons.SUNPIERCER, 12));
        arena.pass(1);
        assertEquals(10_000 - damage, health(second), 1e-9);
    }

    @Test
    void eachTargetRollsItsOwnCritWithTheChanceOfTheWeaponThatShot() {
        var arena = new WeaponArena(HeroClass.ARCHER, ArcherWeapons.SUNPIERCER);
        // Half of the time, twice the damage.
        stats(arena.hero).with(Stat.CRIT_CHANCE, 0.5).with(Stat.CRIT_MULTIPLIER, 2);
        double plain = damage(arena);
        int crits = 0;
        for (int shot = 0; shot < 50; shot++) {
            var near = arena.foe(2, 0, 10_000);
            var far = arena.foe(4, 0, 10_000);
            arena.hero.getComponent(ManaComponent.class).orElseThrow().set(75);
            arena.click();
            stats(arena.hero).with(Stat.CRIT_CHANCE, 0);
            arena.pass(1.2);
            stats(arena.hero).with(Stat.CRIT_CHANCE, 0.5);
            boolean nearCrit = 10_000 - health(near) > plain + 1e-6, farCrit = 10_000 - health(far) > plain + 1e-6;
            if (nearCrit != farCrit) crits++;
            arena.world.despawn(near);
            arena.world.despawn(far);
            arena.pass(WeaponArena.TICK);
        }
        assertTrue(crits > 10 && crits < 40, crits + " of 50 shots crit one of two foes");
    }

    @Test
    void whatTheStormStaffSpentStaysWithItsBolt() {
        var arena = arena(HeroClass.MAGE, ItemInstance.plain(MageWeapons.STORM_STAFF));
        var foe = arena.foe(4, 0, 10_000);
        double damage = damage(arena) * (1 + 0.06 * 30);
        arena.click();
        arena.equip(ItemInstance.plain(MageWeapons.CROOKED_STAFF, 12));
        arena.pass(1);
        assertEquals(10_000 - damage, health(foe), 1e-6);
    }

    @Test
    void aFireballSetsAlightAsTheStaffThatCastItDoes() {
        var arena = arena(HeroClass.MAGE, ItemInstance.plain(MageWeapons.EMBER_STAFF));
        var foe = arena.foe(4, 0, 10_000);
        double damage = damage(arena);
        arena.click();
        arena.equip(ItemInstance.plain(MageWeapons.EMBER_STAFF, 12));
        arena.pass(5);
        assertEquals(10_000 - damage - 9, health(foe), 1e-6);

        arena = arena(HeroClass.MAGE, ItemInstance.plain(MageWeapons.CROOKED_STAFF));
        foe = arena.foe(4, 0, 10_000);
        arena.click();
        arena.equip(ItemInstance.plain(MageWeapons.EMBER_STAFF));
        arena.pass(1);
        assertTrue(health(foe) < 10_000);
        assertFalse(foe.hasComponent(BurningComponent.class), "the other way round");
    }

    @Test
    void anArrowMeetsTheEnchantmentsOfTheBowThatShotIt() {
        var leech = ItemInstance.plain(ArcherWeapons.BOW).withEnchant(new Enchant(Enchantments.LEECH, 3));
        var plain = ItemInstance.plain(ArcherWeapons.LONGBOW);
        assertTrue(healed(leech, plain) > 0);
        assertEquals(0, healed(plain, leech));
    }

    private static double healed(ItemInstance shot, ItemInstance held) {
        var arena = arena(HeroClass.ARCHER, shot);
        arena.foe(4, 0, 10_000);
        var health = arena.hero.getComponent(HealthComponent.class).orElseThrow();
        health.set(20);
        arena.click();
        arena.equip(held);
        arena.pass(1);
        return health.current() - 20;
    }

    @Test
    void laterStrikesOfADaggerKeepTheDamageOfTheFirst() {
        for (boolean up : new boolean[]{true, false}) {
            var weak = ItemInstance.plain(RougeWeapons.DAGGERS);
            var strong = ItemInstance.plain(RougeWeapons.FANGS, 12);
            var arena = arena(HeroClass.ROUGE, up ? weak : strong);
            var foe = arena.foe(1, 0, 10_000);
            double plain = damage(arena), crit = stats(arena.hero).damage(true).orElseThrow();
            arena.click();
            arena.equip(up ? strong : weak);
            arena.pass(1);
            assertArrayEquals(up ? new double[]{plain, plain} : new double[]{0.7 * plain, 0.7 * plain, crit},
                hitsTaken(foe), 1e-9);
        }
    }

    /**
     * Mobs hold no weapon: what they shoot is rolled as it lands, as it always was.
     */
    @Test
    void aShotOfAMobIsRolledAsItLands() {
        var arena = new WeaponArena(HeroClass.ARCHER, ArcherWeapons.BOW);
        var mob = arena.world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(WeaponArena.F + 4, WeaponArena.G, 1))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS))
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.RANGED))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DAMAGE, 5));
        double before = health(arena.hero);
        var shot = ProjectileSpawner.spawn(arena.world, Projectiles.BOLT, mob,
            new Vector3(WeaponArena.F + 3.6f, WeaponArena.G, 1.6f), new Vector3(-12, 0, 0), new Vector2(-1, 0), 0, null);
        assertNull(shot.getComponent(ProjectileComponent.class).orElseThrow().attack);
        stats(mob).with(Stat.DAMAGE, 7);
        arena.pass(1);
        assertEquals(before - 7, health(arena.hero), 1e-9);
    }

    @Test
    void perksThatAreNotTheWeaponsStillFollowTheHero() {
        var arena = arena(HeroClass.ARCHER, ItemInstance.plain(ArcherWeapons.BOW));
        var perks = arena.hero.getComponent(PerksComponent.class).orElseThrow();
        int[] landed = new int[2];
        arena.foe(4, 0, 10_000);
        arena.click();
        perks.add("effect", counting(landed, 0));
        perks.add("weapon", new WeaponHits(counting(landed, 1)));
        arena.pass(1);
        assertEquals(List.of(1, 0), List.of(landed[0], landed[1]));
    }

    private static Perk counting(int[] landed, int i) {
        return new Perk() {
            @Override
            public void onHit(HitResolver hits, Entity self,
                              Entity target, Hit hit) {
                landed[i]++;
            }
        };
    }
}
