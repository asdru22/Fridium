package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.Zones;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouteTest {
    private static final long SEED = 7;

    @Test
    void theSameSeedAndDepthGiveTheSameRoute() {
        for (int depth = 1; depth <= 20; depth++)
            assertEquals(Route.of(SEED, depth).branches(), Route.of(SEED, depth).branches());
    }

    @Test
    void routesDifferAcrossDepthsAndSeeds() {
        var seen = new HashSet<List<Branch>>();
        for (long seed = 0; seed < 20; seed++)
            seen.add(Route.of(seed, 1).branches());
        assertTrue(seen.size() > 1, "seeds decide the route");
        var shapes = new HashSet<List<Integer>>();
        for (int depth = 1; depth <= 20; depth++)
            shapes.add(Route.of(SEED, depth).branches().stream().map(Branch::number).toList());
        assertTrue(shapes.size() > 1, "each depth has its own");
    }

    @Test
    void branchCountsAndLengthsStayWithinTheDepthsTuning() {
        for (long seed = 0; seed < 50; seed++)
            for (int depth = 1; depth <= 10; depth++) {
                var route = Route.of(seed, depth);
                var tuning = RouteTunings.of(depth);
                assertEquals(depth, route.depth());
                int count = route.branches().size();
                if (Zones.of(seed, depth).last()) {
                    assertEquals(0, count, "no side rooms by the campfire");
                    continue;
                }
                assertTrue(count >= tuning.minBranches() && count <= tuning.maxBranches(), "branches " + count);
                for (int n = 1; n <= count; n++) {
                    var branch = route.branch(n);
                    assertEquals(n, branch.number());
                    assertEquals(depth, branch.depth());
                    assertTrue(branch.length() >= tuning.minLength() && branch.length() <= tuning.maxLength());
                }
            }
    }

    @Test
    void everyTuningFitsTheDoorNamesAndTheTableStartsAtDepthOne() {
        assertEquals(1, RouteTunings.ALL.getFirst().fromDepth());
        for (int i = 1; i < RouteTunings.ALL.size(); i++)
            assertTrue(RouteTunings.ALL.get(i - 1).fromDepth() < RouteTunings.ALL.get(i).fromDepth(), "in depth order");
        for (var tuning : RouteTunings.ALL) assertTrue(tuning.maxBranches() <= Route.MAX_BRANCHES, tuning.toString());
        assertThrows(IllegalArgumentException.class, () -> RouteTunings.of(0));
    }

    @Test
    void theSpineRoomHasAnEntranceThenLeadsOnThenIntoEachBranch() {
        var route = Route.of(SEED, 3);
        var exits = route.exits(RoomId.spine(3));
        assertEquals(new Exit(Exit.Way.ENTRANCE, RoomId.spine(2)), exits.getFirst());
        assertEquals(new Exit(Exit.Way.MAIN, RoomId.spine(4)), exits.get(1));
        assertEquals(route.branches().size() + 2, exits.size());
        for (var branch : route.branches())
            assertEquals(new Exit(Exit.Way.BRANCH, branch.room(1)), exits.get(branch.number() + 1));
    }

    @Test
    void theFirstSpineRoomsEntranceLeadsBackToTheLobby() {
        assertEquals(new Exit(Exit.Way.ENTRANCE, null), Route.of(SEED, 1).exits(RoomId.spine(1)).getFirst());
        assertFalse(Exit.Way.ENTRANCE.opens);
        for (var way : Exit.Way.values()) if (way != Exit.Way.ENTRANCE) assertTrue(way.opens, way.id);
    }

    @Test
    void theLastDepthOfAZoneIsACampfireRoomThenTheBosssRoomThenTheNextDepth() {
        for (long seed = 0; seed < 20; seed++) {
            int last = Depths.last(seed);
            var route = Route.of(seed, last);
            var campfire = RoomId.spine(last);
            var boss = RoomId.boss(last);
            assertEquals(List.of(campfire, boss), route.rooms());
            assertTrue(route.has(boss));
            assertEquals(List.of(new Exit(Exit.Way.ENTRANCE, RoomId.spine(last - 1)), new Exit(Exit.Way.MAIN, boss)),
                route.exits(campfire));
            assertEquals(List.of(new Exit(Exit.Way.ENTRANCE, campfire), new Exit(Exit.Way.ONWARD, RoomId.spine(last + 1))),
                route.exits(boss));
            assertEquals(Contents.of(Content.CAMPFIRE, Content.MERCHANT), route.contents(campfire));
            assertEquals(Contents.of(Content.FIGHT, Content.LOOT), route.contents(boss));
            assertEquals(new Exit(Exit.Way.ENTRANCE, boss), Route.of(seed, last + 1).exits(RoomId.spine(last + 1)).getFirst(),
                "the next zone starts behind the boss");
        }
    }

    @Test
    void otherDepthsHaveNoBosssRoom() {
        var route = Route.of(SEED, 2);
        assertFalse(route.has(RoomId.boss(2)));
        assertThrows(IllegalArgumentException.class, () -> route.exits(RoomId.boss(2)));
        assertThrows(IllegalArgumentException.class, () -> route.contents(RoomId.boss(2)));
    }

    @Test
    void everySideBranchIsASingleRoom() {
        for (long seed = 0; seed < 20; seed++)
            for (int depth = 1; depth <= 20; depth++)
                for (var branch : Route.of(seed, depth).branches()) assertEquals(1, branch.length());
    }

    /**
     * A route whose branches are {@code length} rooms long, which no depth's own tuning makes longer than one.
     */
    private static Route withBranchesOf(int length) {
        var tuning = RouteTunings.of(2);
        return Route.of(SEED, 2, new RouteTuning(1, 1, 1, length, length, tuning.spine(), tuning.branch(),
            tuning.fight()));
    }

    @Test
    void aBranchRoomLeadsBackThenOnAndItsLastRoomHasAShortcut() {
        var route = withBranchesOf(3);
        var branch = route.branch(1);
        var spine = route.spine();
        assertEquals(List.of(new Exit(Exit.Way.BACK, spine), new Exit(Exit.Way.ON, branch.room(2))),
            route.exits(branch.room(1)));
        assertEquals(List.of(new Exit(Exit.Way.BACK, branch.room(1)), new Exit(Exit.Way.ON, branch.room(3))),
            route.exits(branch.room(2)));
        assertEquals(List.of(new Exit(Exit.Way.BACK, branch.room(2)), new Exit(Exit.Way.SHORTCUT, spine)),
            route.exits(branch.last()));
    }

    @Test
    void aBranchOfOneRoomHasOnlyItsWayBack() {
        var route = Route.of(SEED, 2);
        var branch = route.branch(1);
        assertEquals(List.of(new Exit(Exit.Way.BACK, route.spine())), route.exits(branch.last()));
    }

    @Test
    void everyRoomIsReachedFromTheSpineAndLeadsBackToIt() {
        for (long seed = 0; seed < 20; seed++) {
            var route = Route.of(seed, 2);
            var reached = new HashSet<RoomId>();
            var next = new ArrayDeque<>(List.of(route.spine()));
            while (!next.isEmpty()) {
                var room = next.poll();
                if (!route.has(room) || !reached.add(room)) continue;
                for (var exit : route.exits(room)) {
                    if (exit.way() == Exit.Way.MAIN) assertEquals(RoomId.spine(3), exit.to());
                    else if (exit.way() == Exit.Way.ENTRANCE) assertEquals(RoomId.spine(1), exit.to());
                    else assertTrue(route.has(exit.to()), exit + " stays in the depth");
                    if (exit.way().opens) next.add(exit.to());
                }
            }
            assertEquals(Set.copyOf(route.rooms()), reached);
            for (var room : route.rooms())
                if (!room.spine()) assertEquals(Exit.Way.BACK, route.exits(room).getFirst().way(), room + " leads back");
        }
    }

    @Test
    void aRoomOfAnotherDepthOrBranchIsNotOnTheRoute() {
        var route = Route.of(SEED, 2);
        int branches = route.branches().size();
        assertFalse(route.has(RoomId.spine(3)));
        assertFalse(route.has(new RoomId(2, branches + 1, 1)));
        assertFalse(route.has(new RoomId(2, 1, route.branch(1).length() + 1)));
        assertThrows(IllegalArgumentException.class, () -> route.exits(RoomId.spine(1)));
        assertThrows(IllegalArgumentException.class, () -> route.branch(branches + 1));
    }

    @Test
    void exitsNameThemselvesForDoorMarkers() {
        assertEquals("main", new Exit(Exit.Way.MAIN, RoomId.spine(2)).name());
        assertEquals("onward", new Exit(Exit.Way.ONWARD, RoomId.spine(2)).name());
        assertEquals("branch 2", new Exit(Exit.Way.BRANCH, new RoomId(1, 2, 1)).name());
        assertEquals("shortcut", new Exit(Exit.Way.SHORTCUT, RoomId.spine(1)).name());
    }

    @Test
    void everyRoomRollsWhatItHoldsTheSameWayEachTime() {
        var spine = new HashSet<Contents>();
        var branch = new HashSet<Contents>();
        for (long seed = 0; seed < 50; seed++)
            for (int depth = 1; depth <= 9; depth++) {
                var route = Route.of(seed, depth);
                if (Zones.of(seed, depth).last()) continue;
                for (var room : route.rooms()) {
                    var contents = route.contents(room);
                    assertEquals(contents, Route.of(seed, depth).contents(room), room + " of seed " + seed);
                    (room.spine() ? spine : branch).add(contents);
                }
            }
        var all = Set.of(Contents.NONE, Contents.of(Content.FIGHT), Contents.of(Content.LOOT),
            Contents.of(Content.FIGHT, Content.LOOT));
        assertEquals(Set.of(Contents.of(Content.FIGHT, Content.LOOT),
            Contents.of(Content.FIGHT, Content.LOOT, Content.MERCHANT),
            Contents.of(Content.FIGHT, Content.LOOT, Content.ENCHANTER),
            Contents.of(Content.FIGHT, Content.LOOT, Content.MERCHANT, Content.ENCHANTER)), spine, "a big area always holds both");
        assertEquals(all, branch, "branch rooms hold each");
    }

    @Test
    void contentsOfARoomOffTheRouteAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Route.of(SEED, 2).contents(RoomId.spine(3)));
    }

    @Test
    void theEditorOffersEveryExitName() {
        var names = Exit.names();
        assertEquals("main", names.getFirst());
        for (long seed = 0; seed < 20; seed++)
            for (int depth : new int[]{1, Depths.last(seed)})
                for (var room : Route.of(seed, depth).rooms())
                    for (var exit : Route.of(seed, depth).exits(room))
                        assertTrue(names.contains(exit.name()), exit.name());
    }
}
