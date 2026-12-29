package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * The level shown on an overhead bar's badge. 0 means none.
 */
final class LevelField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(LevelComponent.class).ifPresent(l -> s.level = l.level);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // A hero's level changes during play; level 0 shows no badge.
        if (b.level > 0) e.getOrAdd(LevelComponent.class, () -> new LevelComponent(b.level)).level = b.level;
        else e.removeComponent(LevelComponent.class);
    }
}
