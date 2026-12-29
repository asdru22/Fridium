package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.DomeComponent;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A dome over the floor: its radius, colours and pulse, from the server's {@link DomeComponent} to the client's
 * {@link DomeIndicatorComponent}.
 */
final class DomeField implements StateField {
    /**
     * Opacity of the inside of the circle a dome stands on, faint as in
     * {@link io.github.asdru22.fridium.content.AreaLook}'s; its outline is solid.
     */
    private static final float FLOOR_FILL = 0.22f;

    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DomeComponent.class).ifPresent(dome -> {
            var look = dome.look();
            s.domeRadius = dome.radius();
            s.domeBottom = look.bottom();
            s.domeMiddle = look.middle();
            s.domeTop = look.top();
            s.domeEdge = look.edge();
            s.domePulse = look.pulse();
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // What is dying, such as a totem, acts no more: its dome would promise what it no longer does.
        if (b.dying) e.removeComponent(DomeIndicatorComponent.class);
        e.getComponent(DomeIndicatorComponent.class).ifPresent(dome -> {
            dome.area.radius = b.domeRadius;
            dome.area.pulse = b.domePulse;
            dome.bottom.set(b.domeBottom);
            dome.middle.set(b.domeMiddle);
            dome.top.set(b.domeTop);
            dome.edge.set(b.domeEdge);
            dome.floor.outline.set(dome.bottom).a = 1;
            dome.floor.fill.set(dome.bottom).a = FLOOR_FILL;
        });
    }
}
