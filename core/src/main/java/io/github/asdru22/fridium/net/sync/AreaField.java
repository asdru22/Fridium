package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A circle on the floor: its radius, colour, fill and pulse, from the server's {@link AreaComponent} to the client's
 * {@link AreaIndicatorComponent}.
 */
final class AreaField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(AreaComponent.class).ifPresent(area -> {
            s.radius = area.radius();
            s.areaColor = area.look().rgba();
            s.areaFill = area.look().fill();
            s.areaPulse = area.look().pulse();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        e.getComponent(AreaIndicatorComponent.class).ifPresent(indicator -> {
            indicator.radius = b.radius;
            indicator.color.set(b.areaColor);
            indicator.fill = b.areaFill;
            indicator.pulse = b.areaPulse;
        });
    }
}
