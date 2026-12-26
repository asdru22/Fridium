package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Whether a fight keeps a door shut: {@link DoorComponent#shut} into the replica's {@link DoorStateComponent}, which
 * changes how the door is drawn.
 */
final class ShutField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DoorComponent.class).ifPresent(door -> s.shut = door.shut);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        e.getComponent(DoorStateComponent.class).ifPresent(door -> door.shut = b.shut);
    }
}
