package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static io.github.asdru22.fridium.content.items.WeaponArena.health;
import static io.github.asdru22.fridium.content.items.WeaponArena.hitsTaken;
import static io.github.asdru22.fridium.content.items.WeaponArena.stats;
import static org.junit.jupiter.api.Assertions.*;

/**
 * What is special about the weapons of archers and about the staffs that set nothing alight.
 */
class RangedWeaponsTest {
    private static WeaponArena arena(HeroClass hero, ItemDef weapon) {
        var arena = new WeaponArena(hero, weapon);
        arena.noCrits();
        return arena;
    }

    private static double damage(WeaponArena arena) {
        return stats(arena.hero).damage(false).orElseThrow();
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    /**
     * Shoots once at {@code count} foes in a row and returns how many it hit, each once.
     */
    private static int hitInARow(HeroClass hero, ItemDef weapon, int count) {
        var arena = arena(hero, weapon);
        var foes = IntStream.range(0, count).mapToObj(i -> arena.foe(1 + 0.8f * i, 0, 100)).toList();
        arena.click();
        arena.pass(2);
        for (var foe : foes) assertTrue(hitsTaken(foe).length <= 1);
        return (int) foes.stream().filter(foe -> health(foe) < 100).count();
    }

    @Test
    void anArrowOfTheLongbowHitsThreeInARow() {
        assertEquals(1, hitInARow(HeroClass.ARCHER, ArcherWeapons.BOW, 5));
        assertEquals(3, hitInARow(HeroClass.ARCHER, ArcherWeapons.LONGBOW, 5));
    }

    @Test
    void sunpiercerHitsEveryFoeInItsWay() {
        assertEquals(9, hitInARow(HeroClass.ARCHER, ArcherWeapons.SUNPIERCER, 9));
    }

    @Test
    void sunpiercerShootsStraightAndTakesManaEachTime() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.SUNPIERCER);
        double cost = stats(arena.hero).value(Stat.ATTACK_MANA_COST), full = arena.mana();
        assertTrue(cost > 0);
        arena.click();
        assertEquals(full - cost, arena.mana(), 1e-9);
        var beam = arena.world.first(ProjectileComponent.class).orElseThrow();
        assertFalse(beam.hasComponent(GravityComponent.class));
        var velocity = beam.getComponent(VelocityComponent.class).orElseThrow().v;
        var before = velocity.cpy();
        arena.pass(0.3);
        assertEquals(before, velocity, "a straight line");

        arena.pass(1);
        arena.hero.getComponent(ManaComponent.class).orElseThrow().set(cost - 1);
        arena.click();
        assertTrue(arena.world.first(ProjectileComponent.class).isEmpty(), "too little mana, no shot");
    }

    @Test
    void aRicochetArrowJumpsToTwoMoreFoesNearNeverOneTwice() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
        // None of the others stands in the arrow's way.
        var first = arena.foe(3, 0, 100);
        var second = arena.foe(3, 2, 100);
        var third = arena.foe(1, 2, 100);
        var fourth = arena.foe(1, 4, 100);
        arena.click();
        arena.pass(1.5);
        double hurt = 100 - damage(arena);
        assertEquals(hurt, health(first), 1e-9);
        assertEquals(hurt, health(second), 1e-9);
        assertEquals(hurt, health(third), 1e-9);
        assertEquals(100, health(fourth), "two jumps, no more");
        assertTrue(arena.world.first(ProjectileComponent.class).isEmpty());
    }

    @Test
    void aRicochetArrowOnlyTwoFoesAreNearHitsEachOnce() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
        var first = arena.foe(3, 0, 100);
        var second = arena.foe(3, 2, 100);
        var far = arena.foe(3, 5.4f, 100);
        arena.click();
        arena.pass(1.5);
        assertEquals(1, hitsTaken(first).length);
        assertEquals(1, hitsTaken(second).length);
        assertEquals(100, health(far), "more than three tiles from the second");
    }

    @Test
    void aRicochetArrowReachesThreeTilesFromTheFoeItHitWhicheverWay() {
        for (var way : new float[][]{{1, 0}, {0, 1}, {0, -1}}) for (float tiles : new float[]{3.3f, 3.4f}) {
            var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
            arena.foe(3, 0, 100);
            var other = arena.foe(3 + way[0] * tiles, way[1] * tiles, 100);
            arena.click();
            arena.pass(1.5);
            assertEquals(tiles < 3.35f ? 100 - damage(arena) : 100, health(other), 1e-9, tiles + " tiles away");
        }
    }

    @Test
    void aRicochetArrowJumpsOnFromWhoeverDodgedItToTheNearest() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
        var first = arena.foe(3, 0, 100);
        stats(first).with(Stat.DODGE_CHANCE, 1);
        var farther = arena.foe(3, -2.5f, 100);
        var nearest = arena.foe(3, 1.5f, 100);
        arena.click();
        arena.pass(0.3);
        assertEquals(100, health(first));
        assertEquals(100 - damage(arena), health(nearest), 1e-9);
        assertEquals(100, health(farther));
    }

    /**
     * Shoots at a foe with {@code other} near it, and lets time pass until the arrow turned to that one.
     */
    private static Entity turned(WeaponArena arena, Entity other) {
        arena.foe(3, 0, 100);
        arena.click();
        var arrow = arena.world.first(ProjectileComponent.class).orElseThrow();
        for (int i = 0; i < 60 && flight(arrow).goal == null; i++) arena.pass(WeaponArena.TICK);
        assertSame(other, flight(arrow).goal);
        return arrow;
    }

    private static ProjectileComponent flight(Entity arrow) {
        return arrow.getComponent(ProjectileComponent.class).orElseThrow();
    }

    @Test
    void aRicochetArrowFollowsAGoalThatWalks() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
        var second = arena.foe(3, 2.5f, 100);
        var arrow = turned(arena, second);
        assertFalse(arrow.hasComponent(GravityComponent.class), "it flies straight");
        pos(second).x += 1;
        arena.pass(0.5);
        assertEquals(100 - damage(arena), health(second), 1e-9);
    }

    @Test
    void aRicochetArrowFallsOnceItsGoalIsDead() {
        var arena = arena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW);
        var second = arena.foe(3, 2.5f, 100);
        var arrow = turned(arena, second);
        second.getComponent(HealthComponent.class).orElseThrow().set(0);
        arena.pass(WeaponArena.TICK);
        assertNull(flight(arrow).goal);
        assertTrue(arrow.hasComponent(GravityComponent.class));
        arena.pass(3);
        assertFalse(arena.world.contains(arrow));
    }

    @Test
    void aRicochetArrowDoesNotJumpThroughAWall() {
        var arena = new WeaponArena(HeroClass.ARCHER, ArcherWeapons.RICOCHET_BOW, 1, 1, CombatRecord.NONE,
            (f, g) -> g == WeaponArena.G + 1);
        arena.noCrits();
        var first = arena.foe(3, 0, 100);
        var behind = arena.foe(3, 2, 100);
        arena.click();
        arena.pass(1.5);
        assertEquals(100 - damage(arena), health(first), 1e-9);
        assertEquals(100, health(behind));
    }

    @Test
    void sparkWandCostsNoMana() {
        var arena = arena(HeroClass.MAGE, MageWeapons.SPARK_WAND);
        arena.hero.getComponent(ManaComponent.class).orElseThrow().set(0);
        stats(arena.hero).with(Stat.MANA_REGEN, 0);
        var foe = arena.foe(3, 0, 100);
        arena.click();
        arena.pass(0.5);
        assertEquals(100 - damage(arena), health(foe), 1e-9);
        assertEquals(0, arena.mana());
    }

    /**
     * Shoots the Storm Staff once with {@code mana} left: mana after it, and damage dealt as a share of the weapon's.
     */
    private static double[] storm(double mana, boolean lobby) {
        var arena = arena(HeroClass.MAGE, MageWeapons.STORM_STAFF);
        stats(arena.hero).with(Stat.MANA_REGEN, 0);
        if (lobby) arena.hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        arena.hero.getComponent(ManaComponent.class).orElseThrow().set(mana);
        assertEquals(Combat.canPayAttack(arena.hero, stats(arena.hero)), mana >= 4 || lobby,
            "what the client is told must be what the server does");
        var foe = arena.foe(3, 0, 10_000);
        arena.click();
        double left = arena.mana();
        // What it hits with is settled as it leaves, not as it lands.
        arena.hero.getComponent(ManaComponent.class).orElseThrow().set(1);
        arena.pass(0.5);
        return new double[]{left, (10_000 - health(foe)) / damage(arena)};
    }

    @Test
    void theStormStaffSpendsAQuarterOfTheManaLeftAndHitsAsHardAsItSpent() {
        assertArrayEquals(new double[]{90, 1 + 30 * 0.06}, storm(120, false), 1e-6);
        assertArrayEquals(new double[]{30, 1 + 10 * 0.06}, storm(40, false), 1e-6);
    }

    @Test
    void whatTheStormStaffSpentCountsForNoOtherStaff() {
        var arena = arena(HeroClass.MAGE, MageWeapons.STORM_STAFF);
        arena.click();
        arena.equip(ItemInstance.plain(MageWeapons.CROOKED_STAFF));
        arena.pass(1);
        var foe = arena.foe(3, 0, 1000);
        arena.click();
        arena.pass(1);
        assertEquals(1000 - damage(arena), health(foe), 1e-9, "the other staff's shots are plain");
    }

    @Test
    void theStormStaffTakesAtLeastFourManaAndIsRefusedWithLess() {
        assertArrayEquals(new double[]{4, 1 + 4 * 0.06}, storm(8, false), 1e-6);
        assertArrayEquals(new double[]{0, 1 + 4 * 0.06}, storm(4, false), 1e-6);
        assertArrayEquals(new double[]{3.9, 0}, storm(3.9, false), 1e-6);
    }

    @Test
    void theStormStaffTakesNothingWhereTimeStandsStill() {
        assertArrayEquals(new double[]{120, 1 + 30 * 0.06}, storm(120, true), 1e-6);
    }

    @Test
    void theStarterWeaponsShootOverAFlatFloor() {
        for (var weapon : new ItemDef[]{ArcherWeapons.BOW, MageWeapons.CROOKED_STAFF}) {
            var arena = arena(weapon == ArcherWeapons.BOW ? HeroClass.ARCHER : HeroClass.MAGE, weapon);
            var foe = arena.foe(4, 0, 100);
            arena.click();
            arena.pass(1);
            assertEquals(100 - damage(arena), health(foe), 1e-9, weapon.id());
        }
        assertEquals(Level.FLOOR_H, pos(arena(HeroClass.ARCHER, ArcherWeapons.BOW).hero).z);
    }
}
