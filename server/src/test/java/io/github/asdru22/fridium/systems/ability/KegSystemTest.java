package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.content.level.Level;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.upgrades.EternalLight;
import io.github.asdru22.fridium.combat.upgrades.ThornyGround;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static io.github.asdru22.fridium.systems.ability.KegArena.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Powder Keg and Minefield without any other skill: where kegs stand, what sets them off and what they do then.
 */
@ExtendWith(TestItems.class)
class KegSystemTest {
    private static final double DAMAGE = 35, MINE_DAMAGE = 21;

    private final KegArena arena = new KegArena();

    private void place(float f, float g) {
        arena.cast(Abilities.POWDER_KEG, f, g);
    }

    private static void assertAt(float f, float g, Vector3 at) {
        assertEquals(f, at.x, 1e-3);
        assertEquals(g, at.y, 1e-3);
        assertEquals(FLOOR, at.z, 1e-3);
    }

    @Test
    void aKegStandsAtTheCursorButNoFurtherThanItsRange() {
        place(12, 10);
        assertAt(12, 10, arena.kegs().getFirst());
        place(10, 18);
        assertAt(10, 13, arena.kegs().getFirst());
        stats(arena.archer).with(Stat.KEG_RANGE, 3);
        place(10, 18);
        assertAt(10, 16, arena.kegs().getFirst());
    }

    @Test
    void aKegWithoutRoomStandsAtTheNearestPlaceTowardTheHero() {
        pos(arena.archer).y = 1;
        place(10, -2);
        var at = arena.kegs().getFirst();
        // The map ends at -0.5.
        assertTrue(at.y > -0.5f && at.y < 0, "" + at);
        assertEquals(10, at.x, 1e-3);
    }

    @Test
    void aSecondOneTakesThePlaceOfTheFirstWithoutABlast() {
        place(12, 10);
        var foe = arena.foe(12, 11);
        place(8, 10);
        assertEquals(1, arena.kegs().size());
        assertAt(8, 10, arena.kegs().getFirst());
        assertEquals(0, lost(foe));
    }

    @Test
    void itGoesInTimeWithoutABlast() {
        place(12, 10);
        var foe = arena.foe(12, 11);
        arena.pass(9.9f);
        assertEquals(1, arena.kegs().size());
        arena.pass(0.2f);
        assertEquals(0, arena.kegs().size());
        assertEquals(0, lost(foe));
    }

    @Test
    void itGoesWithItsDeadOwner() {
        place(12, 10);
        arena.archer.getComponent(HealthComponent.class).orElseThrow().set(0);
        arena.pass(0.1f);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void anArrowOfTheArcherSetsItOffAndGoesNoFurther() {
        place(12, 10);
        var near = arena.foe(12, 12.9f);
        var far = arena.foe(12, 13.4f);
        var friend = arena.actor(Team.HEROES, 12, 9);
        // In the arrow's way, had the keg not stopped it.
        var behind = arena.foe(13.5f, 10);
        arena.arrow(arena.archer, 10.5f, 10);
        arena.pass(0.5f);
        assertEquals(0, arena.kegs().size());
        assertEquals(DAMAGE, lost(near), 1e-3, "once");
        assertTrue(pos(near).y > 13, "pushed away");
        assertEquals(0, lost(far));
        assertEquals(0, lost(friend));
        assertEquals(0, lost(arena.archer));
        assertEquals(DAMAGE, lost(behind), 1e-3);
    }

    @Test
    void aFoeInFrontStopsAPlainArrowButNotAPiercingOne() {
        place(13, 10);
        var front = arena.foe(12, 10);
        arena.arrow(arena.archer, 10.5f, 10);
        arena.pass(0.4f);
        assertEquals(1, arena.kegs().size());
        assertEquals(1, lost(front), 1e-3);
        arena.pass(1);
        arena.arrow(arena.archer, 10.5f, 10).pierce = 1;
        arena.pass(0.4f);
        assertEquals(0, arena.kegs().size());
        assertEquals(1 + DAMAGE, lost(front), 1e-3);
    }

    @Test
    void aKegTakesPierceAsAFoeDoes() {
        place(12, 10);
        var behind = arena.foe(13.5f, 10);
        arena.arrow(arena.archer, 10.5f, 10).pierce = 1;
        arena.pass(0.5f);
        assertEquals(DAMAGE + 1, lost(behind), 1e-3);
    }

    @Test
    void aBoltOfLightSetsItOff() {
        place(12, 10);
        Abilities.LIGHT_BEAM.cast(arena.world, arena.archer, new Vector3(15, 10, Level.FLOOR_H));
        arena.pass(0.5f);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void aBeamThatStaysSetsItOff() {
        place(12, 10);
        arena.learn(new EternalLight(0.15, 0.2f, 15, 90));
        arena.cast(Abilities.CHARGED_SHOT, 15, 10);
        arena.pass(0.3f);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void aHeavyArrowSetsOffThoseItLandsOn() {
        place(12, 10);
        arena.cast(Abilities.HEAVY_ARROW, 12.5f, 10);
        for (int i = 0; i < 300 && !arena.kegs().isEmpty(); i++) arena.pass(0.02f);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void aHeavyArrowElsewhereDoesNot() {
        place(12, 10);
        arena.cast(Abilities.HEAVY_ARROW, 5, 10);
        arena.pass(5);
        assertEquals(1, arena.kegs().size());
    }

    @Test
    void aRainOfArrowsSetsItOff() {
        // So many that one surely falls on it.
        stats(arena.archer).with(Stat.ARROW_RAIN_ARROWS, 300);
        place(12, 10);
        arena.cast(Abilities.ARROW_RAIN, 12, 10);
        arena.pass(8);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void whatIsNotTheArchersOwnShotFliesPast() {
        place(12, 10);
        var totem = arena.world.spawn()
            .addComponent(TotemComponent.class, new TotemComponent(Totems.SHIELD, arena.archer, "test"));
        for (var by : List.of(totem, arena.hero(2, 2), arena.foe(2, 4))) arena.arrow(by, 10.8f, 10);
        arena.pass(0.4f);
        assertEquals(1, arena.kegs().size());
    }

    @Test
    void groundThatHurtsFoesDoesNotSetItOff() {
        place(12, 10);
        new ThornyGround(4, 0.5f, 4).landed(arena.world, arena.archer, new Vector3(12, 10, FLOOR), new Sphere(2));
        assertTrue(arena.world.first(HurtingGroundComponent.class).isPresent());
        arena.pass(2);
        assertEquals(1, arena.kegs().size());
    }

    @Test
    void itShowsNoDamageNumber() {
        place(12, 10);
        var keg = arena.world.first(KegComponent.class).orElseThrow();
        arena.shoot(arena.kegs().getFirst());
        assertFalse(keg.hasComponent(HitsTakenComponent.class));
    }

    @Test
    void foesWalkOverAPlainKeg() {
        place(12, 10);
        arena.foe(12, 10);
        arena.pass(2);
        assertEquals(1, arena.kegs().size());
    }

    @Test
    void itDealsWhatAnyAbilityWould() {
        stats(arena.archer).with(Stat.KEG_POWER, 20).with(Stat.ABILITY_DAMAGE, 3);
        assertEquals(Combat.abilityHit(arena.archer, DAMAGE * 1.2).amount(), Abilities.POWDER_KEG.hit(arena.archer).amount(), 1e-6);
        stats(arena.archer).with(Stat.KEG_REACH, 0.75);
        place(12, 10);
        var foe = arena.foe(12, 13.6f);
        arena.shoot(arena.kegs().getFirst());
        assertEquals(DAMAGE * 1.2 + 3, lost(foe), 1e-3);
    }

    @Test
    void aMinefieldIsATriangleAroundTheCursor() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        var kegs = arena.kegs();
        assertEquals(3, kegs.size());
        assertAt(13.5f, 10, kegs.getFirst());
        for (var keg : kegs) assertEquals(1.5f, Math.hypot(keg.x - 12, keg.y - 10), 1e-3);
    }

    @Test
    void aKegOfAMinefieldWithoutRoomStandsNearerToTheMiddle() {
        pos(arena.archer).x = WALL - 3;
        arena.cast(Abilities.MINEFIELD, WALL - 1, 10);
        assertEquals(3, arena.kegs().size());
        for (var keg : arena.kegs()) assertTrue(keg.x < WALL - 0.5f, "" + keg);
    }

    @Test
    void aStepSetsOffOnlyThatKegOfAMinefieldOnceItIsArmed() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        var foe = arena.foe(13.5f, 10.5f);
        arena.pass(0.4f);
        assertEquals(3, arena.kegs().size());
        arena.pass(0.2f);
        assertEquals(2, arena.kegs().size());
        assertEquals(MINE_DAMAGE, lost(foe), 1e-3);
    }

    @Test
    void stepsBesideAKegOrOfFriendsDoNothing() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        arena.foe(13.5f, 11);
        arena.actor(Team.HEROES, 13.5f, 10);
        arena.pass(1);
        assertEquals(3, arena.kegs().size());
    }

    @Test
    void aMinefieldStandsForTwentySeconds() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        arena.pass(19.9f);
        assertEquals(3, arena.kegs().size());
        arena.pass(0.2f);
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void severalStruckAtOnceEachHurt() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        var foe = arena.foe(12, 10);
        for (var keg : arena.kegs()) arena.arrow(arena.archer, keg.x - 0.2f, keg.y);
        arena.pass(0.05f);
        assertEquals(3 * MINE_DAMAGE, lost(foe), 1e-3);
    }
}
