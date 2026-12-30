package io.github.asdru22.fridium.server.lock;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.server.route.Exit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GuardsTest {
    private static final PlacedProp DOOR = new PlacedProp(Props.DOOR, 50, 98, "main");

    private static Marker mob(int f, int g) {
        return new Marker(MarkerKind.MOB, f, g, "orcs");
    }

    @Test
    void theNearestGroupGuardsAndGroupsStandingApartDoNot() {
        // Three groups of a big area: in front of the door, half way, and by the entrance.
        var front = List.of(mob(50, 92), mob(52, 91), mob(54, 90), mob(56, 89));
        var mobs = new ArrayList<>(List.of(mob(50, 50), mob(51, 50), mob(3, 3), mob(62, 89)));
        mobs.addAll(front);
        assertEquals(Set.copyOf(front), Guards.of(mobs, DOOR), "chained link by link, 6 tiles past the last one not");
    }

    @Test
    void theOrderOfTheMarkersChangesNothing() {
        // Two markers equally near, too far apart to chain.
        var mobs = new ArrayList<>(List.of(mob(46, 95), mob(54, 95), mob(54, 93)));
        var guards = Guards.of(mobs, DOOR);
        Collections.reverse(mobs);
        assertEquals(guards, Guards.of(mobs, DOOR));
        assertEquals(Set.of(mob(46, 95)), guards);
    }

    @Test
    void aSmallRoomWithoutMobsHasNoGuards() {
        assertEquals(Set.of(), Guards.of(List.of(), DOOR));
    }

    @Test
    void eachWayLocksItsOwnKindOfDoor() {
        var mobs = List.of(mob(50, 96), mob(5, 5));
        var guarded = Set.of(mob(50, 96));
        assertEquals(guarded, Exit.Way.MAIN.lock.keepers(mobs, DOOR));
        for (var way : List.of(Exit.Way.BRANCH, Exit.Way.ENTRANCE))
            assertEquals(Set.of(), way.lock.keepers(mobs, DOOR), way.id);
        for (var way : List.of(Exit.Way.BACK, Exit.Way.ON, Exit.Way.SHORTCUT))
            assertEquals(Set.copyOf(mobs), way.lock.keepers(mobs, DOOR), way.id);
    }
}
