package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Whether foes cannot see it ({@link HiddenComponent}): its replica gets one too, and is drawn faint.
 */
final class HiddenField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        if (e.hasComponent(HiddenComponent.class)) s.hidden = true;
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.hidden == e.hasComponent(HiddenComponent.class)) return;
        if (b.hidden) e.addComponent(HiddenComponent.class, new HiddenComponent());
        else e.removeComponent(HiddenComponent.class);
    }
}
