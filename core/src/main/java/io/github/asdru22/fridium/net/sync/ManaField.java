package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Current and maximum mana, for the own hero's HUD.
 */
final class ManaField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(ManaComponent.class).ifPresent(m -> {
            s.mana = (float) m.current();
            s.maxMana = (float) m.max();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // Maximum first: equipment changes it, and the new value may be above the old maximum.
        e.getComponent(ManaComponent.class).ifPresent(m -> {
            m.setMax(b.maxMana);
            m.set(b.mana);
        });
    }
}
