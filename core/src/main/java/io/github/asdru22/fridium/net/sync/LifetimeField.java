package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.LifetimeComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Seconds left of something that lasts a while, such as a totem, and its whole lifetime: the time-left bar.
 */
final class LifetimeField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(TotemComponent.class).ifPresent(totem -> {
            s.lifeLeft = totem.lifeLeft;
            s.lifetime = totem.def.lifetime();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // Interpolated like the position, so the bar drains smoothly between snapshots.
        e.getComponent(LifetimeComponent.class).ifPresent(life -> {
            life.setMax(b.lifetime);
            life.set(a.lifeLeft + (b.lifeLeft - a.lifeLeft) * alpha);
        });
    }
}
