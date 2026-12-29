package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Whether it faces where it aims ({@link FaceAimComponent}): its replica gets one too, which only the own hero's
 * prediction reads; others are drawn the way the server faces them.
 */
final class FaceAimField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        if (e.hasComponent(FaceAimComponent.class)) s.facesAim = true;
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.facesAim == e.hasComponent(FaceAimComponent.class)) return;
        if (b.facesAim) e.addComponent(FaceAimComponent.class, new FaceAimComponent());
        else e.removeComponent(FaceAimComponent.class);
    }
}
