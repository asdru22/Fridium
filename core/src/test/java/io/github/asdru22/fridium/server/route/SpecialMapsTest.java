package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.TileChange;
import io.github.asdru22.fridium.level.area.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The two maps the game ships with for a zone's last depth, as they are drawn and as a run fills them.
 */
class SpecialMapsTest {
    /**
     * Tiles a boss charges; an arena leaves as much beside each pillar.
     */
    private static final int CHARGE = 6;
    private static final Level CAMPFIRE = Depths.map("campfire"), BOSS = Depths.map("boss");

    private static RoomRequest boss(long seed, int depth) {
        return RoomRequest.of(RoomId.boss(depth), Route.of(seed, depth), seed);
    }

    private static Spot at(Marker marker) {
        return new Spot(marker.f(), marker.g());
    }

    /**
     * Every tile walked to from {@code from} over floor as high.
     */
    private static Set<Spot> walked(Level level, Spot from) {
        var seen = new HashSet<Spot>();
        var next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) {
            var at = next.poll();
            if (!level.inside(at.f(), at.g()) || level.solid(at.f(), at.g())
                || level.top(at.f(), at.g()) != level.top(from.f(), from.g()) || !seen.add(at)) continue;
            next.addAll(List.of(new Spot(at.f() + 1, at.g()), new Spot(at.f() - 1, at.g()),
                new Spot(at.f(), at.g() + 1), new Spot(at.f(), at.g() - 1)));
        }
        return seen;
    }

    @Test
    void everythingOnBothMapsIsReachedFromTheEntrance() {
        for (var level : List.of(CAMPFIRE, BOSS)) {
            var entrance = level.markers(MarkerKind.DOOR).stream().filter(d -> d.ref().equals("entrance")).findFirst()
                .orElseThrow();
            var walked = walked(level, at(entrance));
            var spots = new HashSet<Spot>();
            for (var marker : level.markers()) {
                assertTrue(walked.contains(at(marker)), marker + " cut off");
                assertTrue(spots.add(at(marker)), "two markers at " + marker);
            }
        }
    }

    @Test
    void doorsLeanOnAWall() {
        for (var level : List.of(CAMPFIRE, BOSS))
            for (var door : level.markers(MarkerKind.DOOR)) {
                boolean back = door.turn() == 0;
                assertTrue(back || door.turn() == 3, door.toString());
                assertTrue(level.solid(door.f() + (back ? 0 : 1), door.g() + (back ? 1 : 0)), "no wall behind " + door);
            }
    }

    private static List<Spot> pillars() {
        var pillars = new ArrayList<Spot>();
        for (int f = 1; f < BOSS.width() - 1; f++)
            for (int g = 1; g < BOSS.height() - 1; g++) if (BOSS.solid(f, g)) pillars.add(new Spot(f, g));
        return pillars;
    }

    @Test
    void theArenaHasFourPillarsEachWithRoomForAChargeAllAround() {
        assertEquals(25, BOSS.width());
        assertEquals(25, BOSS.height());
        var pillars = pillars();
        assertEquals(4, pillars.size());
        for (var pillar : pillars)
            for (int[] way : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}})
                for (int step = 1; step <= CHARGE; step++)
                    assertFalse(BOSS.solid(pillar.f() + way[0] * step, pillar.g() + way[1] * step),
                        step + " tiles from " + pillar);
    }

    /**
     * A level in play only ever opens up, so a pillar must be one that may.
     */
    @Test
    void aPillarOfTheArenaMayFallToFloor() {
        var level = Depths.map("boss");
        for (var pillar : pillars()) {
            var fall = new TileChange(pillar.f(), pillar.g(), List.of(Blocks.CASTLE_FLOOR), null);
            assertTrue(level.opens(fall), pillar.toString());
            level.change(fall);
            assertFalse(level.solid(pillar.f(), pillar.g()));
            assertEquals(level.top(12, 12), level.top(pillar.f(), pillar.g()), "level with the floor");
        }
    }

    @Test
    void theTraderHasAPlaceNearTheCampfireWithNothingBesideIt() {
        var trader = TraderPlace.byCampfire(CAMPFIRE).orElseThrow();
        var fire = at(CAMPFIRE.markers(MarkerKind.CAMPFIRE).getFirst());
        assertEquals(trader, TraderPlace.byCampfire(CAMPFIRE).orElseThrow(), "the same every visit");
        assertTrue(Math.hypot(trader.f() - fire.f(), trader.g() - fire.g()) <= 3, trader + " by " + fire);
        assertTrue(walked(CAMPFIRE, fire).contains(trader));
        for (var marker : CAMPFIRE.markers())
            assertTrue(Math.max(Math.abs(marker.f() - trader.f()), Math.abs(marker.g() - trader.g())) > 1,
                marker + " beside " + trader);
        assertTrue(TraderPlace.byCampfire(BOSS).isEmpty(), "no campfire, no trader");
    }

    @Test
    void theArenaIsFilledWithTheFightOfItsDepthInGroups() {
        var places = BOSS.markers(MarkerKind.MOB).stream().map(SpecialMapsTest::at).toList();
        var entrance = BOSS.markers(MarkerKind.DOOR).stream().filter(d -> d.ref().equals("entrance")).findFirst()
            .orElseThrow();
        var kinds = new HashSet<String>();
        int lancers = 0;
        for (long seed = 0; seed < 60; seed++) {
            var filled = MapFill.fill(BOSS, boss(seed, Depths.last(seed)));
            var mobs = filled.markers(MarkerKind.MOB);
            for (var mob : mobs) {
                kinds.add(mob.ref());
                assertTrue(places.contains(at(mob)), mob.toString());
                assertTrue(Math.hypot(mob.f() - entrance.f(), mob.g() - entrance.g()) > 9, mob + " by the entrance");
                assertNotNull(filled.pool(mob.ref()));
                if (!mob.ref().equals("orc_lancer")) continue;
                lancers++;
                assertTrue(mobs.stream().anyMatch(b -> b != mob && b.ref().equals("orc_lancer")
                    && Math.hypot(b.f() - mob.f(), b.g() - mob.g()) <= 2), "a lancer alone: seed " + seed);
            }
            assertNull(filled.pools().stream().filter(p -> p.name().equals(MapFill.GROUPS)).findFirst().orElse(null));
        }
        assertEquals(Set.of("orc", "orc_brute", "orc_lancer", "orc_scout"), kinds, "not only the map's own orc");
        assertTrue(lancers > 20, "lancers " + lancers);
    }

    @Test
    void whatAMapNamesItselfStaysAsItIs() {
        var b = Level.builder(4, 1);
        for (int f = 0; f < 4; f++) b.column(f, 0, List.of(Blocks.GRASS));
        var level = b.pool(Level.parse("O").pool(Level.PARSED_POOL)).mark(new Marker(MarkerKind.MOB, 0, 0, Level.PARSED_POOL))
            .mark(new Marker(MarkerKind.CHEST, 1, 0, "chest_prize")).build();
        assertSame(level, MapFill.fill(level, boss(1, Depths.last(1))), "nothing to fill");
    }
}
