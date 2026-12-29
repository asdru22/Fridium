package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: a mob that links with others like it ({@link io.github.asdru22.fridium.content.enemies.SpearWall}).
 */
public final class SpearWallComponent implements Component {
    /**
     * Tiles within which it links with another.
     */
    public final float range;
    /**
     * Those it is linked to now, set anew every tick by
     * {@link io.github.asdru22.fridium.systems.combat.SpearWallSystem}.
     */
    public final List<Entity> linked = new ArrayList<>();

    public SpearWallComponent(float range) {
        this.range = range;
    }
}
