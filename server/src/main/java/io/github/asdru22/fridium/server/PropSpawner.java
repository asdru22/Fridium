package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Turns one kind of prop a map places into what stands there in the match; {@link PropSpawners} holds one per kind.
 */
interface PropSpawner {
    /**
     * Spawns {@code at}, not on the ground yet. Returns every entity it takes; none if it stands for nothing here, such
     * as a door without an exit.
     */
    List<Entity> spawn(PlacedProp at);
}
