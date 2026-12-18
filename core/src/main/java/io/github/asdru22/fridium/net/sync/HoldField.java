package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.hold.HoldComponent;
import io.github.asdru22.fridium.components.hold.HoldStateComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How far a hero's player is through holding the button on something, such as a door or a grave
 * ({@link HoldComponent}), into the replica's {@link HoldStateComponent}, for the cursor's bar.
 */
final class HoldField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        s.hold = e.getComponent(HoldComponent.class).map(HoldComponent::fraction).orElse(0f);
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
