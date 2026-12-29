package io.github.asdru22.fridium.server.lock;

import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.server.route.Exit;

import java.util.Map;

/**
 * Gives each door of a room of the run the mob markers that keep it shut ({@link DoorComponent#keepers}), as its
 * exit's {@link Exit.Way#lock} says.
 */
public final class DoorLocks {
    private DoorLocks() {
    }

    /**
     * Locks the doors of {@code world}, which stand on the markers of {@code doors}, for the mobs of {@code level}.
     */
    public static void apply(World world, Level level, Map<Marker, Exit> doors) {
        var mobs = level.markers(MarkerKind.MOB);
        doors.forEach((marker, exit) -> world.each(DoorComponent.class, TransformComponent.class, (door, t) -> {
            if (Math.round(t.pos.x) == marker.f() && Math.round(t.pos.y) == marker.g())
                door.keepers = exit.way().lock.keepers(mobs, marker);
        }));
    }
}
