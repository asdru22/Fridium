package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.render.TauntMarkComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How many times a mob was taunted: a change shows the taunt mark over it.
 */
final class TauntField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(AggroComponent.class).ifPresent(aggro -> s.taunts = aggro.taunts);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        e.getComponent(TauntMarkComponent.class).ifPresent(mark -> mark.see(b.taunts));
    }
}
