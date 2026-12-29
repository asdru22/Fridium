package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Lifts what was just spawned onto its tile: every spawner puts things at {@link Level#FLOOR_H}, and a tile may be
 * raised.
 */
final class Grounding {
    private Grounding() {
    }

    /**
     * Puts {@code e} on the top of the tile of {@code level} it stands on; returns it.
     */
    static Entity ground(Level level, Entity e) {
        e.getComponent(TransformComponent.class).ifPresent(t -> {
            t.pos.z = level.top(Math.round(t.pos.x), Math.round(t.pos.y));
            e.getComponent(RoamComponent.class).ifPresent(roam -> roam.home.z = t.pos.z);
        });
        return e;
    }

    /**
     * Puts {@code e} on the floor of {@code level} that something on its tile at height {@code h} stands on, such as
     * the one under a bridge rather than the bridge; on the tile's top if there is none. Returns it.
     */
    static Entity ground(Level level, Entity e, float h) {
        ground(level, e);
        e.getComponent(TransformComponent.class).ifPresent(t -> {
            float floor = level.floor(Ground.tile(t.pos.x), Ground.tile(t.pos.y), h + Collision.EPSILON);
            if (!Float.isNaN(floor)) t.pos.z = floor;
        });
        return e;
    }
}
