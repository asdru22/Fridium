package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.DoorHoldComponent;
import io.github.asdru22.fridium.components.inventory.DoorHoldStateComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How far a hero's player is through holding a door open: {@link DoorHoldComponent} into the replica's
 * {@link DoorHoldStateComponent}, for the cursor's bar.
 */
final class DoorHoldField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DoorHoldComponent.class).ifPresent(hold -> s.doorHold = hold.fraction(Door.HOLD));
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.doorHold <= 0) {
            e.removeComponent(DoorHoldStateComponent.class);
            return;
        }
        // A new hold starts from the newer state rather than sliding back from the old one.
        float from = a.doorHold <= b.doorHold ? a.doorHold : 0;
        e.getOrAdd(DoorHoldStateComponent.class, DoorHoldStateComponent::new).fraction = from + (b.doorHold - from) * alpha;
    }
}
