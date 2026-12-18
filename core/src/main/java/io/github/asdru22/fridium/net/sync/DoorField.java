package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.inventory.DoorStateComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;

/**
 * Who a door waits for before it opens: {@link DoorComponent#waiting} into the replica's {@link DoorStateComponent},
 * which the host's leave-behind window reads.
 */
final class DoorField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DoorComponent.class).ifPresent(door -> s.waiting = door.waiting.toArray(String[]::new));
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.waiting == null) return;
        e.getComponent(DoorStateComponent.class).ifPresent(door -> door.waiting = List.of(b.waiting));
    }
}
