package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.FightSize;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.Zones;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class GeneratedRoomsTest {
    private static final FightSize FIGHTS = RouteTunings.of(1).fight();

    private static final GeneratedRooms ROOMS = new GeneratedRooms();

    private static Level build(long seed, RoomId room) {
        return ROOMS.level(RoomRequest.of(room, Route.of(seed, room.depth()), seed));
    }

    @Test
    void theSameRoomIsBuiltTheSameWay() {
        for (long seed = 0; seed < 5; seed++)
            for (var room : Route.of(seed, 2).rooms())
                assertEquals(LevelFormat.writeCompact(build(seed, room)), LevelFormat.writeCompact(build(seed, room)));
    }

    @Test
    void roomsDiffer() {
        var seen = new HashSet<String>();
        for (long seed = 0; seed < 10; seed++) seen.add(LevelFormat.writeCompact(build(seed, RoomId.spine(1))));
        assertTrue(seen.size() > 5, "seeds decide the room");
    }

    @Test
    void everyRoomHasOneDoorPerExitNamedForIt() {
        for (long seed = 0; seed < 30; seed++)
            for (int depth = 1; depth <= 4; depth++) {
                var route = Route.of(seed, depth);
                for (var room : route.rooms()) {
                    var level = build(seed, room);
                    var names = level.props(Props.DOOR).stream().map(PlacedProp::ref).toList();
                    assertEquals(route.exits(room).stream().map(Exit::name).toList(), names, room.toString());
                    assertEquals(1, level.markers(MarkerKind.HERO).size());
                }
            }
    }

    @Test
    void aRoomHoldsTheMarkersOfItsContents() {
        for (long seed = 0; seed < 30; seed++) {
            var route = Route.of(seed, 3);
            for (var room : route.rooms()) {
                var contents = route.contents(room);
                var level = build(seed, room);
                assertEquals(contents.has(Content.FIGHT), !level.markers(MarkerKind.MOB).isEmpty(), room + " " + contents);
                assertEquals(contents.has(Content.LOOT) ? 1 : 0, level.props(Props.CHEST).size(),
                    room + " " + contents);
                int mobs = level.markers(MarkerKind.MOB).size();
                if (mobs > 0) assertTrue(mobs >= FIGHTS.min() && mobs <= FIGHTS.most(), "mobs " + mobs);
            }
        }
    }

    @Test
    void chestsAreOrdinaryButABosssWhichIsBetterFromTheSecondZoneOn() {
        for (int depth = 1; depth <= 12; depth++)
            for (long seed = 0; seed < 5; seed++)
                for (var room : Route.of(seed, depth).rooms()) {
                    var table = !room.boss() ? LootTables.CHEST
                        : Zones.of(seed, depth).zone() == 1 ? LootTables.BOSS_CHEST : LootTables.GREATER_BOSS_CHEST;
                    for (var chest : build(seed, room).props(Props.CHEST))
                        assertEquals(LootTables.id(table), chest.ref(), room.toString());
                }
    }

    @Test
    void deeperFightsHaveMoreMobs() {
        var room = RoomId.spine(1);
        var deep = new RoomId(1 + FIGHTS.depthsPerMob() * 3, 0, 0);
        int shallow = mobs(room, 1);
        int deeper = mobs(deep, 1);
        assertEquals(shallow + 3, deeper);
        var deepest = new RoomId(1000, 0, 0);
        assertEquals(FIGHTS.most(), mobs(deepest, 1));
    }

    private static int mobs(RoomId room, long seed) {
        return Content.FIGHT.clusters(fight(room), new SplittableRandom(seed)).stream().mapToInt(c -> c.pieces().size()).sum();
    }

    /**
     * A request for {@code room} holding a fight, whatever its route says.
     */
    private static RoomRequest fight(RoomId room) {
        return new RoomRequest(room, List.of(), Contents.of(Content.FIGHT), Zones.of(1, room.depth()), 1);
    }

    /**
     * The mobs of every group {@code depth}'s fights hold over many rolls, by id.
     */
    private static Set<List<String>> groups(int depth) {
        var seen = new HashSet<List<String>>();
        for (long seed = 0; seed < 300; seed++)
            for (var cluster : Content.FIGHT.clusters(fight(RoomId.spine(depth)), new SplittableRandom(seed)))
                seen.add(cluster.pieces().stream().map(piece -> piece.thing().ref()).toList());
        return seen;
    }

    @Test
    void aKindOfOrcJoinsPerDepthAndEarlierGroupsStay() {
        assertEquals(Set.of(List.of("orc"), List.of("orc", "orc"), List.of("orc", "orc", "orc")), groups(1));
        var first = List.of("orc", "orc_brute", "orc_lancer", "orc_scout");
        for (int depth = 1; depth <= 4; depth++) {
            var kinds = new HashSet<String>();
            groups(depth).forEach(kinds::addAll);
            assertEquals(new HashSet<>(first.subList(0, depth)), kinds, "depth " + depth);
            if (depth > 1) assertTrue(groups(depth).containsAll(groups(depth - 1)), "depth " + depth);
        }
        assertTrue(groups(5).contains(List.of("orc_lancer", "orc_lancer", "orc_scout")));
    }

    @Test
    void theMobsOfAGroupStartNextToEachOther() {
        int[] near = {0}, all = {0};
        for (long seed = 0; seed < 100; seed++)
            for (int depth = 1; depth <= 12; depth++)
                for (var room : Route.of(seed, depth).rooms()) {
                    var contents = Route.of(seed, depth).contents(room);
                    if (!contents.has(Content.FIGHT)) continue;
                    // Lancers only come in pairs.
                    var lancers = build(seed, room).markers(MarkerKind.MOB).stream()
                        .filter(m -> m.ref().equals("orc_lancer")).toList();
                    for (var a : lancers) {
                        all[0]++;
                        if (lancers.stream().anyMatch(b -> a != b
                            && Math.hypot(a.f() - b.f(), a.g() - b.g()) <= 2)) near[0]++;
                    }
                }
        assertTrue(all[0] > 100, "lancers " + all[0]);
        assertEquals(all[0], near[0], "lancers within reach of another");
    }

    @Test
    void everythingStandsOnFloorAllElseReaches() {
        for (long seed = 0; seed < 30; seed++)
            for (var room : Route.of(seed, 2).rooms()) {
                var level = build(seed, room);
                var hero = level.markers(MarkerKind.HERO).getFirst();
                var reached = reach(level, hero.f(), hero.g());
                var spots = new HashSet<Long>();
                for (var placed : level.placed()) {
                    assertFalse(level.closed(placed.f(), placed.g()), placed + " in " + room);
                    assertTrue(reached.contains(key(placed.f(), placed.g())), placed + " cut off in " + room);
                    assertTrue(spots.add(key(placed.f(), placed.g())), "two things on one tile in " + room);
                }
            }
    }

    @Test
    void mobsStandAwayFromWhereHeroesAppear() {
        for (long seed = 0; seed < 30; seed++)
            for (var room : Route.of(seed, 1).rooms()) {
                var level = build(seed, room);
                var hero = level.markers(MarkerKind.HERO).getFirst();
                for (var mob : level.markers(MarkerKind.MOB))
                    assertTrue(Math.max(Math.abs(mob.f() - hero.f()), Math.abs(mob.g() - hero.g()))
                        >= GeneratedRooms.AWAY_DISTANCE, mob + " in " + room);
            }
    }

    @Test
    void onlyDoorsHaveAWallBehindThem() {
        for (long seed = 0; seed < 30; seed++)
            for (int depth = 1; depth <= 6; depth++)
                for (var room : Route.of(seed, depth).rooms())
                    DoorWalls.assertOnlyBehindDoors(build(seed, room), room.toString());
    }

    @Test
    void doorsAreByTheBackEdgesApart() {
        for (long seed = 0; seed < 200; seed++) {
            var rng = new SplittableRandom(seed);
            int min = GeneratedRooms.BRANCH_MIN + 2;
            var spots = GeneratedRooms.doorSpots(1 + Route.MAX_BRANCHES, min, min, rng);
            assertEquals(1 + Route.MAX_BRANCHES, spots.size());
            for (var a : spots) {
                if (a.turn() == 0) assertEquals(min - 2, a.at().g(), "by the edge at +g");
                else assertEquals(min - 2, a.at().f(), "by the edge at +f");
                for (var b : spots)
                    if (a != b && a.turn() == b.turn())
                        assertTrue(Math.abs(a.at().f() - b.at().f()) + Math.abs(a.at().g() - b.at().g()) >= GeneratedRooms.DOOR_SPACING);
            }
        }
    }

    private static long key(int f, int g) {
        return (long) f << 32 | g;
    }

    /**
     * Tiles walked to from (f, g) over tiles that are not closed.
     */
    private static HashSet<Long> reach(Level level, int f, int g) {
        var seen = new HashSet<Long>();
        var next = new ArrayDeque<int[]>(List.of(new int[]{f, g}));
        while (!next.isEmpty()) {
            var at = next.poll();
            if (!level.inside(at[0], at[1]) || level.closed(at[0], at[1]) || !seen.add(key(at[0], at[1]))) continue;
            next.add(new int[]{at[0] + 1, at[1]});
            next.add(new int[]{at[0] - 1, at[1]});
            next.add(new int[]{at[0], at[1] + 1});
            next.add(new int[]{at[0], at[1] - 1});
        }
        return seen;
    }
}
