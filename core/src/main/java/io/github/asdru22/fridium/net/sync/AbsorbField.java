package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How much damage its {@link AbsorbComponent} still takes, for health bars: its replica has one too while there is any
 * left. The seconds left stay on the server.
 */
final class AbsorbField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(AbsorbComponent.class).ifPresent(absorb -> s.absorb = (float) absorb.amount);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.absorb > 0) e.getOrAdd(AbsorbComponent.class, () -> new AbsorbComponent(0, 0)).amount = b.absorb;
        else e.removeComponent(AbsorbComponent.class);
    }
}
