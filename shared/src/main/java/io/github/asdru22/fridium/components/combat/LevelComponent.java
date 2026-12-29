package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * How high a level an entity is. Only stored for now; the health bar shows it in a badge.
 */
public final class LevelComponent implements Component {
    public int level;

    public LevelComponent(int level) {
        this.level = level;
    }
}
