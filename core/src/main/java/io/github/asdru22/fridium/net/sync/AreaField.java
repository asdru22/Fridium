package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A circle on the floor: its radius, outline and fill colours and pulse, from the server's {@link AreaComponent} to the client's
 * {@link AreaIndicatorComponent}.
 */
final class AreaField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(AreaComponent.class).ifPresent(area -> {
            s.radius = area.radius();
            s.areaOutline = area.look().outline();
            s.areaFill = area.look().fill();
            s.areaPulse = area.look().pulse();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // What is dying, such as a totem, acts no more: its circle would promise what it no longer does.
        if (b.dying) e.removeComponent(AreaIndicatorComponent.class);
        e.getComponent(AreaIndicatorComponent.class).ifPresent(indicator -> {
            indicator.area.radius = b.radius;
            indicator.outline.set(b.areaOutline);
            indicator.fill.set(b.areaFill);
            indicator.area.pulse = b.areaPulse;
        });
    }
}
