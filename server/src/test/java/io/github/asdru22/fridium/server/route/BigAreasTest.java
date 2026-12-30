package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.content.terrain.AreaSize;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.level.RoomTemplate;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.area.Spot;
import io.github.asdru22.fridium.server.lock.Guards;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every big area a run may meet, open land and castles alike.
 */
class BigAreasTest {
    private static final int SEEDS = 25;
    /**
     * Depths looked at with each seed: small ones, growing ones and full-size ones.
     */
    private static final int DEPTHS = 16;
    private static final BigAreas AREAS = new BigAreas();
    private static final RoomCatalog CATALOG = RoomCatalog.ofRun(Map.of());

    /**
     * A big area, as the catalog of the run builds it.
     */
    private record Built(RoomRequest request, Level level, String pin) {
        /**
         * Where NPCs stand.
         */
        List<Spot> npcs() {
            return level.props(Props.NPC).stream().map(BigAreasTest::at).toList();
        }

        PlacedProp door(Exit.Way way) {
            return level.props(Props.DOOR).stream().filter(d -> d.ref().equals(way.id)).findFirst().orElseThrow();
        }

        boolean castle() {
            return request.zone().terrain() instanceof CastleDef;
        }

        @Override
        public String toString() {
            return request.zone().terrain().id() + " of " + request.room() + " with seed " + request.seed();
        }
    }

    private static List<Built> built;

    @BeforeAll
    static void build() {
        built = LongStream.range(0, SEEDS).boxed().flatMap(seed -> IntStream.rangeClosed(1, DEPTHS)
            .filter(depth -> !Zones.of(seed, depth).last())
            .mapToObj(depth -> request(seed, depth))).toList().parallelStream().map(request -> {
            var room = CATALOG.build(request, null);
            return new Built(request, room.level(), room.pin());
        }).toList();
    }

    private static RoomRequest request(long seed, int depth) {
        return RoomRequest.of(RoomId.spine(depth), Route.of(seed, depth), seed);
    }

    private static void everywhere(Consumer<Built> check) {
        built.forEach(check);
    }

    @Test
    void theCatalogAnswersEverySpineRoomButAZonesLastWithABigAreaNeverTheFallback() {
        everywhere(area -> assertEquals(BigAreas.PIN + area.request.zone().terrain().id(), area.pin, area.toString()));
        assertTrue(built.stream().anyMatch(Built::castle) && !built.stream().allMatch(Built::castle));
    }

    @Test
    void aHandMadeSpineMapNeverReplacesABigArea() {
        var route = Route.of(7, 1);
        var request = RoomRequest.of(route.spine(), route, 7);
        var map = HandMadeRoomsTest.fitting(route, 4);
        assertTrue(RoomFit.misfit(request, map).isEmpty(), "the map would fit");
        var maps = Map.of("saved", new RoomTemplate(map,
            new RoomPlacement(RoomPlacement.Slot.CAMPFIRE, 1, RoomPlacement.NO_LIMIT, 1)));
        assertTrue(RoomCatalog.ofRun(maps).build(request, null).pin().startsWith(BigAreas.PIN));
    }

    @Test
    void sideRoomsAreLeftToOtherSources() {
        var route = Route.of(7, 1);
        var request = RoomRequest.of(route.branch(1).room(1), route, 7);
        assertTrue(AREAS.answer(request).isEmpty());
        assertEquals(GeneratedRooms.PIN, CATALOG.build(request, null).pin());
    }

    @Test
    void theRoomsOfAZonesLastDepthAreLeftToOtherSources() {
        var route = Route.of(7, Depths.last(7));
        for (var room : route.rooms()) {
            var request = RoomRequest.of(room, route, 7);
            assertTrue(AREAS.answer(request).isEmpty(), room.toString());
            assertTrue(AREAS.rebuild(request, BigAreas.PIN + "castle").isEmpty(), room.toString());
        }
    }

    @Test
    void theSameRequestBuildsTheSameLevelAndItsPinRebuildsIt() {
        for (var area : built.subList(0, 2 * DEPTHS)) {
            var tiles = LevelFormat.writeCompact(area.level);
            assertEquals(tiles, LevelFormat.writeCompact(CATALOG.build(request(area), null).level()), area.toString());
            var again = CATALOG.build(request(area), area.pin);
            assertEquals(area.pin, again.pin());
            assertEquals(tiles, LevelFormat.writeCompact(again.level()), area.toString());
            assertTrue(AREAS.rebuild(request(area), "area:0:meadow").isEmpty(), "another version's");
            assertTrue(AREAS.rebuild(request(area), GeneratedRooms.PIN).isEmpty(), "not its pin");
        }
    }

    private static RoomRequest request(Built area) {
        var asked = area.request;
        return new RoomRequest(asked.room(), asked.exits(), asked.contents(), asked.zone(), asked.seed());
    }

    @Test
    void everyExitHasADoorOfItsNameLeaningOnAWall() {
        everywhere(area -> {
            var level = area.level;
            var doors = level.props(Props.DOOR);
            assertEquals(area.request.exits().stream().map(Exit::name).toList(), doors.stream().map(PlacedProp::ref).toList());
            assertEquals("", misfit(area), area.toString());
            for (var door : doors) {
                boolean back = door.turn() == 0;
                assertTrue(back || door.turn() == 3, door.toString());
                assertTrue(level.closed(door.f() + (back ? 0 : 1), door.g() + (back ? 1 : 0)), "no wall behind " + door);
                assertFalse(level.closed(door.f() - (back ? 0 : 1), door.g() - (back ? 1 : 0)), "no way to " + door);
                assertEquals(Level.FLOOR_H, level.top(door.f(), door.g()), door.toString());
            }
        });
    }

    /**
     * Pillars stand on a floor; nothing else is built of walls but what doors lean on.
     */
    @Test
    void onlyDoorsHaveAWallBehindThem() {
        everywhere(area -> DoorWalls.assertOnlyBehindDoors(area.level, area.toString()));
    }

    /**
     * Why the area does not fit its room, or nothing.
     */
    private static String misfit(Built area) {
        return RoomFit.misfit(area.request, area.level).orElse("");
    }

    @Test
    void heroesReachEveryDoorMobChestAndNpcFromTheEntrance() {
        everywhere(BigAreasTest::reachable);
    }

    private static void reachable(Built area) {
        var steps = walk(area.level, area.door(Exit.Way.ENTRANCE));
        var spots = new HashSet<Spot>();
        for (var placed : area.level.placed()) {
            assertTrue(steps.containsKey(at(placed)), placed + " cut off in " + area);
            assertTrue(spots.add(at(placed)), "two things at " + placed + " in " + area);
        }
        for (var npc : area.npcs()) for (var spot : spots) if (!spot.equals(npc))
            assertTrue(Math.max(Math.abs(spot.f() - npc.f()), Math.abs(spot.g() - npc.g())) > 1,
                spot + " beside the NPC of " + area);
        assertEquals(1, area.level.markers(MarkerKind.HERO).size());
    }

    /**
     * On open land the walk over the NPC is little longer than the path from the entrance to the exit, which may be a
     * good deal longer than the shortest walk; in a castle than the shortest walk.
     */
    @Test
    void npcsStandNearTheWay() {
        everywhere(BigAreasTest::npcsNearTheWay);
    }

    private static void npcsNearTheWay(Built area) {
        var from = walk(area.level, area.door(Exit.Way.ENTRANCE));
        var to = walk(area.level, area.door(Exit.Way.MAIN));
        var exit = at(area.door(Exit.Way.MAIN));
        int way = area.castle() ? from.get(exit) : walk(area.level, area.door(Exit.Way.ENTRANCE),
            spot -> area.level.column(spot.f(), spot.g()).getLast().block() == Blocks.GRASS_PATH).get(exit);
        for (var npc : area.npcs()) {
            int over = from.get(npc) + to.get(npc);
            // At most two tiles between it and the path, so three steps there and three back.
            double most = area.castle() ? way * 1.5 + 8 : way + 6;
            assertTrue(over <= most, "NPC " + (over - way) + " tiles off a way of " + way + " in " + area);
        }
    }

    /**
     * Where two are due, each has a place of its own. The blacksmith is in no area, only in campfire rooms.
     */
    @Test
    void aMerchantStandsInEveryBigAreaOfTheRunWithAnEnchanterInEveryOther() {
        everywhere(area -> {
            int number = area.request.zone().area().orElse(0);
            var due = new HashSet<String>();
            if (number > 0) due.add(Npcs.MERCHANT.id());
            if (number % 2 == 1) due.add(Npcs.ENCHANTER.id());
            var there = area.level.props(Props.NPC).stream().map(PlacedProp::ref).toList();
            assertEquals(due, new HashSet<>(there), area.toString());
            assertEquals(due.size(), there.size(), area.toString());
            if (due.size() == 2) assertTrue(distance(area.npcs().get(0), area.npcs().get(1)) >= 4, area.toString());
        });
        for (var npc : List.of(Npcs.MERCHANT, Npcs.ENCHANTER)) assertTrue(built.stream().filter(Built::castle).flatMap(area ->
            area.level.props(Props.NPC).stream()).anyMatch(at -> at.ref().equals(npc.id())), npc + " in castles too");
        assertTrue(built.stream().anyMatch(area -> area.npcs().size() == 2));
    }

    /**
     * As every other area has: here with the enchanter in any of them.
     */
    @Test
    void twoNpcsFitInAnyAreaApartFromEachOther() {
        built.parallelStream().map(area -> {
            var request = area.request;
            var sides = request.exits().stream().filter(exit -> exit.way() == Exit.Way.BRANCH).map(Exit::name).toList();
            var order = new AreaOrder(request.room().depth(), Exit.Way.ENTRANCE.id, Exit.Way.MAIN.id, sides,
                LootTables.CHEST, List.of(Npcs.MERCHANT, Npcs.ENCHANTER));
            return new Built(request, request.zone().terrain().area(order, request.seed()), null);
        }).forEach(area -> {
            var npcs = area.npcs();
            assertEquals(2, npcs.size());
            double apart = distance(npcs.get(0), npcs.get(1));
            assertTrue(apart >= 4, "NPCs " + apart + " apart in " + area);
            reachable(area);
            int depth = area.request.room().depth();
            // On the smallest land the second may end up well off the way.
            if (depth >= 6) npcsNearTheWay(area);
            int mobs = area.level.markers(MarkerKind.MOB).size();
            if (!area.castle()) assertTrue(mobs >= AreaSize.at(depth).mobs().min(), mobs + " mobs in " + area);
        });
    }

    @Test
    void theExitIsAcrossTheAreaFromTheEntrance() {
        everywhere(area -> {
            var entrance = area.door(Exit.Way.ENTRANCE);
            var exit = area.door(Exit.Way.MAIN);
            int steps = walk(area.level, entrance).get(at(exit));
            assertTrue(steps >= 35, steps + " steps in " + area);
            if (!area.castle()) assertTrue(distance(at(entrance), at(exit)) > 20, area.toString());
        });
    }

    /**
     * Who guards the exit is told from the mob markers alone ({@link Guards}).
     */
    @Test
    void oneCampGuardsTheExitClearlyApartFromTheOthers() {
        everywhere(area -> {
            var exit = area.door(Exit.Way.MAIN);
            var mobs = area.level.markers(MarkerKind.MOB);
            var guards = Guards.of(mobs, exit);
            assertTrue(guards.size() >= 4 && guards.size() <= 5, guards.size() + " guards in " + area);
            for (var mob : mobs) {
                if (guards.contains(mob)) assertTrue(distance(at(mob), at(exit)) < 9, "guard far from the exit of " + area);
                else for (var guard : guards) assertTrue(distance(at(mob), at(guard)) > 9, mob + " near the guards of " + area);
            }
        });
    }

    @Test
    void campsAreApartFromEachOtherAndFromWhereHeroesArrive() {
        everywhere(area -> {
            var mobs = area.level.markers(MarkerKind.MOB);
            var entrance = at(area.door(Exit.Way.ENTRANCE));
            for (var a : mobs) {
                assertTrue(distance(at(a), entrance) > 9, a + " by the entrance of " + area);
                for (var b : mobs) {
                    double apart = distance(at(a), at(b));
                    assertTrue(apart < 3 || apart > 9, a + " and " + b + " are " + apart + " apart in " + area);
                }
            }
        });
    }

    /**
     * Lancers only come in pairs, whose spear wall needs them side by side.
     */
    @Test
    void theMobsOfAGroupStandTogetherAndAreOfTheDepth() {
        int[] lancers = {0};
        everywhere(area -> {
            var mobs = area.level.markers(MarkerKind.MOB);
            for (var a : mobs) if (a.ref().equals("orc_lancer")) {
                lancers[0]++;
                assertTrue(mobs.stream().anyMatch(b -> a != b && b.ref().equals("orc_lancer")
                    && distance(at(a), at(b)) <= 2), a + " alone in " + area);
            }
            int depth = area.request.room().depth();
            if (depth == 1) assertTrue(mobs.stream().allMatch(m -> m.ref().equals("orc")));
            if (depth < 4) assertTrue(mobs.stream().noneMatch(m -> m.ref().equals("orc_scout")));
        });
        assertTrue(lancers[0] > 100, "lancers " + lancers[0]);
    }

    @Test
    void areasGrowWithTheDepthUntilFullSize() {
        everywhere(area -> {
            if (area.castle()) return;
            var size = AreaSize.at(area.request.room().depth());
            int mobs = area.level.markers(MarkerKind.MOB).size();
            assertTrue(mobs >= size.mobs().min() && mobs <= size.mobs().max(), mobs + " mobs in " + area);
        });
        assertEquals(70, Terrains.MEADOW.scaled(AreaSize.at(1).landShare()).length());
        assertEquals(100, Terrains.MEADOW.scaled(AreaSize.at(AreaSize.FULL_FROM).landShare()).length());
        assertEquals(new AreaSize(1), AreaSize.at(AreaSize.FULL_FROM));
        assertEquals(new AreaSize(1), AreaSize.at(1000));
    }

    @Test
    void chestsAreOrdinaryAtEveryDepth() {
        everywhere(area -> {
            var table = LootTables.CHEST_ID;
            var chests = area.level.props(Props.CHEST);
            assertEquals(AreaSize.CHESTS, chests.size(), area.toString());
            for (var chest : chests) assertEquals(table, chest.ref(), area.toString());
        });
    }

    private static Spot at(Placed thing) {
        return new Spot(thing.f(), thing.g());
    }

    private static double distance(Spot a, Spot b) {
        return Math.hypot(a.f() - b.f(), a.g() - b.g());
    }

    /**
     * Steps from {@code from} to each tile a hero gets to and back from: straight ones, up or down a block at most.
     */
    private static Map<Spot, Integer> walk(Level level, Placed from) {
        return walk(level, from, spot -> true);
    }

    /**
     * As {@link #walk(Level, Placed)}, but only over tiles that are {@code open}.
     */
    private static Map<Spot, Integer> walk(Level level, Placed from, Predicate<Spot> open) {
        var steps = new HashMap<Spot, Integer>();
        steps.put(at(from), 0);
        var next = new ArrayDeque<>(List.of(at(from)));
        while (!next.isEmpty()) {
            var at = next.poll();
            for (var to : List.of(new Spot(at.f() + 1, at.g()), new Spot(at.f() - 1, at.g()),
                new Spot(at.f(), at.g() + 1), new Spot(at.f(), at.g() - 1)))
                if (!level.closed(to.f(), to.g()) && open.test(to) && Math.abs(level.top(to.f(), to.g()) - level.top(at.f(), at.g())) <= 1
                    && steps.putIfAbsent(to, steps.get(at) + 1) == null) next.add(to);
        }
        return steps;
    }
}
