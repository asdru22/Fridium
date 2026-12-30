package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.level.Pillars;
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

    private static Spot at(Placed thing) {
        return new Spot(thing.f(), thing.g());
    }

    /**
     * Every tile walked to from {@code from} over floor as high.
     */
    private static Set<Spot> walked(Level level, Spot from) {
        var seen = new HashSet<Spot>();
        var next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) {
            var at = next.poll();
            if (!level.inside(at.f(), at.g()) || level.closed(at.f(), at.g())
                || level.top(at.f(), at.g()) != level.top(from.f(), from.g()) || !seen.add(at)) continue;
            next.addAll(List.of(new Spot(at.f() + 1, at.g()), new Spot(at.f() - 1, at.g()),
                new Spot(at.f(), at.g() + 1), new Spot(at.f(), at.g() - 1)));
        }
        return seen;
    }

    @Test
    void everythingOnBothMapsIsReachedFromTheEntrance() {
        for (var level : List.of(CAMPFIRE, BOSS)) {
            var entrance = level.props(Props.DOOR).stream().filter(d -> d.ref().equals("entrance")).findFirst()
                .orElseThrow();
            var walked = walked(level, at(entrance));
            var spots = new HashSet<Spot>();
            for (var placed : level.placed()) {
                assertTrue(walked.contains(at(placed)), placed + " cut off");
                assertTrue(spots.add(at(placed)), "two things at " + placed);
            }
        }
    }

    @Test
    void doorsLeanOnAWallAndNothingElseIsWalledOff() {
        DoorWalls.assertOnlyBehindDoors(CAMPFIRE, "the campfire room");
        DoorWalls.assertOnlyBehindDoors(BOSS, "the boss's room");
    }

    private static List<Spot> pillars() {
        var pillars = new ArrayList<Spot>();
        for (int f = 1; f < BOSS.width() - 1; f++)
            for (int g = 1; g < BOSS.height() - 1; g++) if (BOSS.closed(f, g)) pillars.add(new Spot(f, g));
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
                    assertFalse(BOSS.closed(pillar.f() + way[0] * step, pillar.g() + way[1] * step),
                        step + " tiles from " + pillar);
    }

    @Test
    void aPillarOfTheArenaMayFallToFloor() {
        var level = Depths.map("boss");
        for (var pillar : pillars()) {
            var fall = new TileChange(pillar.f(), pillar.g(), Blocks.stack(Blocks.CASTLE_FLOOR));
            level.change(fall);
            assertFalse(level.closed(pillar.f(), pillar.g()));
            assertEquals(level.top(12, 12), level.top(pillar.f(), pillar.g()), "level with the floor");
        }
    }

    @Test
    void theMerchantAndTheBlacksmithStandNearTheCampfireWithNothingBesideThem() {
        var npcs = CAMPFIRE.props(Props.NPC);
        assertEquals(List.of(Npcs.MERCHANT.id(), Npcs.BLACKSMITH.id()), npcs.stream().map(PlacedProp::ref).toList());
        var fire = at(CAMPFIRE.props(Props.CAMPFIRE).getFirst());
        for (var npc : npcs) {
            var trader = at(npc);
            assertTrue(Math.hypot(trader.f() - fire.f(), trader.g() - fire.g()) <= 3, trader + " by " + fire);
            assertTrue(walked(CAMPFIRE, fire).contains(trader));
            assertFalse(CAMPFIRE.column(trader.f(), trader.g()).getLast().block().flat(), "in a plant");
            for (var placed : CAMPFIRE.placed()) if (!placed.equals(npc))
                assertTrue(Math.max(Math.abs(placed.f() - trader.f()), Math.abs(placed.g() - trader.g())) > 1,
                    placed + " beside " + trader);
        }
    }

    /**
     * The map and the generated room that stands in for it.
     */
    @Test
    void bothKindsOfBosssRoomHoldTheDruidWithNothingBesideHim() {
        for (long seed = 0; seed < 20; seed++) {
            var request = boss(seed, Depths.last(seed));
            for (var level : List.of(MapFill.fill(BOSS, request), new GeneratedRooms().level(request))) {
                assertTrue(RoomFit.misfit(request, level).isEmpty());
                var npcs = level.props(Props.NPC);
                assertEquals(List.of(Npcs.DRUID.id()), npcs.stream().map(PlacedProp::ref).toList());
                var druid = npcs.getFirst();
                assertFalse(level.column(druid.f(), druid.g()).getLast().block().flat(), "in a plant");
                for (var placed : level.placed()) if (!placed.equals(druid))
                    assertTrue(Math.max(Math.abs(placed.f() - druid.f()), Math.abs(placed.g() - druid.g())) > 1,
                        placed + " beside " + druid);
            }
        }
    }

    @Test
    void theArenaIsFilledWithTheZonesBossAndItsChest() {
        var middle = new Spot(12, 12);
        for (long seed = 0; seed < 20; seed++) {
            int depth = Depths.last(seed);
            var filled = MapFill.fill(BOSS, boss(seed, depth));
            var mobs = filled.markers(MarkerKind.MOB);
            assertEquals(1, mobs.size());
            assertEquals(middle, at(mobs.getFirst()));
            var pool = filled.pool(mobs.getFirst().ref());
            assertEquals(List.of(Zones.of(seed, depth).boss()), pool.entries().stream().map(SpawnPool.Entry::enemy).toList());
            assertEquals(LootTables.id(Zones.of(seed, depth).zone() == 1 ? LootTables.BOSS_CHEST : LootTables.GREATER_BOSS_CHEST), filled.props(Props.CHEST).getFirst().ref());
            assertEquals(1, filled.pools().size(), "the map's own pool is gone");
        }
    }

    @Test
    void theArenasPillarsAreThoseABossBringsDown() {
        var standing = Pillars.standing(BOSS).stream().map(at -> new Spot(at.x, at.y)).toList();
        assertEquals(new HashSet<>(pillars()), new HashSet<>(standing));
        var level = Depths.map("boss");
        for (var at : standing) level.change(Pillars.fall(level, at.f(), at.g()));
        assertTrue(Pillars.standing(level).isEmpty());
        assertTrue(pillars().stream().allMatch(at -> level.column(at.f(), at.g()).equals(Blocks.stack(Blocks.CASTLE_FLOOR))));
    }

    @Test
    void whatAMapNamesItselfStaysAsItIs() {
        var b = Level.builder(4, 1);
        for (int f = 0; f < 4; f++) b.column(f, 0, Blocks.stack(Blocks.GRASS));
        var level = b.pool(Level.parse("O").pool(Level.PARSED_POOL)).mark(new Marker(MarkerKind.MOB, 0, 0, Level.PARSED_POOL))
            .place(new PlacedProp(Props.CHEST, 1, 0, "chest_prize")).build();
        assertSame(level, MapFill.fill(level, boss(1, Depths.last(1))), "nothing to fill");
    }
}
