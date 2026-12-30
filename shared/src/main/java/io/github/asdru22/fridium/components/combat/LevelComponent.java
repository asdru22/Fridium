package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * How high a level an entity is: a hero's own, or the depth an enemy spawned at. Only shown, in a badge on the health bar.
 */
public final class LevelComponent implements Component {
    public int level;

    public LevelComponent(int level) {
        this.level = level;
    }
}
