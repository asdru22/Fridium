package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.level.area.DoorSpot;
import io.github.asdru22.fridium.level.area.Spot;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks what a room of the run is closed off by, for the tests of all that build one.
 */
final class DoorWalls {
    private DoorWalls() {
    }

    /**
     * Fails unless {@code level}'s only walls are the pieces its doors lean on, and nobody walks off its edge.
     */
    static void assertOnlyBehindDoors(Level level, String room) {
        var behind = new HashSet<Spot>();
        for (var door : level.markers(MarkerKind.DOOR))
            behind.addAll(new DoorSpot(new Spot(door.f(), door.g()), door.turn()).wall());
        for (int f = 0; f < level.width(); f++)
            for (int g = 0; g < level.height(); g++) {
                var spot = new Spot(f, g);
                var stack = level.column(f, g);
                assertEquals(behind.contains(spot), stack.equals(DoorSpot.WALL), spot + " of " + room);
                boolean edge = f == 0 || g == 0 || f == level.width() - 1 || g == level.height() - 1;
                if (edge && !behind.contains(spot))
                    assertTrue(Set.of(List.of(), Blocks.stack(Blocks.BARRIER)).contains(stack), spot + " of " + room);
            }
    }
}
