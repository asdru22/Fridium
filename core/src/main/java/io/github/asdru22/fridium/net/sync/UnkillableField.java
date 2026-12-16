package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Whether it can be killed: what cannot has no health worth showing, so its replica loses its overhead bar.
 */
final class UnkillableField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        if (e.hasComponent(UnkillableComponent.class)) s.unkillable = true;
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.unkillable) e.removeComponent(OverheadBarComponent.class);
    }
}
