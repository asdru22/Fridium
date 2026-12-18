package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;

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
}
