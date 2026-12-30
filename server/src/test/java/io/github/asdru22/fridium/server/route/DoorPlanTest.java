package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DoorPlanTest {
    private static final Exit MAIN = new Exit(Exit.Way.MAIN, RoomId.spine(2));
    private static final Exit FIRST = new Exit(Exit.Way.BRANCH, new RoomId(1, 1, 1));
    private static final Exit SECOND = new Exit(Exit.Way.BRANCH, new RoomId(1, 2, 1));
    private static final List<Exit> EXITS = List.of(MAIN, FIRST, SECOND);

    private static PlacedProp door(int f, String ref) {
        return new PlacedProp(Props.DOOR, f, 0, ref);
    }

    @Test
    void aMarkerNamingAnExitIsThatExitAndTheOthersFollowInOrder() {
        var a = door(0, "lobby");
        var b = door(1, "branch 2");
        var c = door(2, "main");
        var plan = DoorPlan.of(EXITS, List.of(a, b, c));
        assertEquals(Map.of(a, FIRST, b, SECOND, c, MAIN), plan);
        assertEquals(List.of(a, b, c), List.copyOf(plan.keySet()), "in marker order");
    }

    @Test
    void doorsNamingNothingTakeTheExitsInOrder() {
        var a = door(0, "x");
        var b = door(1, "x");
        var c = door(2, "x");
        assertEquals(Map.of(a, MAIN, b, FIRST, c, SECOND), DoorPlan.of(EXITS, List.of(a, b, c)));
    }

    @Test
    void aMarkerLeftOverGetsNoDoorAndAnExitLeftOverNoWay() {
        var a = door(0, "x");
        var b = door(1, "main");
        var c = door(2, "main");
        assertEquals(Map.of(a, FIRST, b, MAIN, c, SECOND), DoorPlan.of(EXITS, List.of(a, b, c)),
            "a second marker naming one exit takes another");
        assertEquals(Map.of(a, MAIN), DoorPlan.of(EXITS, List.of(a)));
        assertEquals(Map.of(a, MAIN), DoorPlan.of(List.of(MAIN), List.of(a, door(1, "y"))));
    }

    @Test
    void anEntranceTakesOnlyAMarkerNamingItSoAnOlderMapKeepsItsMainDoor() {
        var entrance = new Exit(Exit.Way.ENTRANCE, null);
        var a = door(0, "x");
        var b = door(1, "x");
        assertEquals(Map.of(a, MAIN), DoorPlan.of(List.of(entrance, MAIN), List.of(a)));
        assertEquals(Map.of(a, MAIN, b, FIRST), DoorPlan.of(List.of(entrance, MAIN, FIRST), List.of(a, b)));
        var named = door(2, "entrance");
        assertEquals(Map.of(a, MAIN, named, entrance), DoorPlan.of(List.of(entrance, MAIN), List.of(a, named)));
    }
}
