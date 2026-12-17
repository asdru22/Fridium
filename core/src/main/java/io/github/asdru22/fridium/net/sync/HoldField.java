package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.DoorHoldComponent;
import io.github.asdru22.fridium.components.inventory.HoldStateComponent;
import io.github.asdru22.fridium.components.level.ReviveComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How far a hero's player is through holding the button on something: a door ({@link DoorHoldComponent}) or a grave
 * ({@link ReviveComponent}), into the replica's {@link HoldStateComponent}, for the cursor's bar. A player holds one
 * thing at a time, so the further of the two is the one held.
 */
final class HoldField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        float door = e.getComponent(DoorHoldComponent.class).map(hold -> hold.fraction(Door.HOLD)).orElse(0f);
        float revive = e.getComponent(ReviveComponent.class).map(hold -> hold.fraction(Tombstone.REVIVE)).orElse(0f);
        s.hold = Math.max(door, revive);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.hold <= 0) {
            e.removeComponent(HoldStateComponent.class);
            return;
        }
        // A new hold starts from the newer state rather than sliding back from the old one.
        float from = a.hold <= b.hold ? a.hold : 0;
        e.getOrAdd(HoldStateComponent.class, HoldStateComponent::new).fraction = from + (b.hold - from) * alpha;
    }
}
