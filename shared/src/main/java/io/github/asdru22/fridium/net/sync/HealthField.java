package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Current and maximum health, for health bars.
 */
final class HealthField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(HealthComponent.class).ifPresent(h -> {
            s.health = (float) h.current();
            s.maxHealth = (float) h.max();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // Maximum first: equipment changes it, and the new value may be above the old maximum.
        e.getComponent(HealthComponent.class).ifPresent(h -> {
            h.setMax(b.maxHealth);
            h.set(b.health);
        });
    }
}
