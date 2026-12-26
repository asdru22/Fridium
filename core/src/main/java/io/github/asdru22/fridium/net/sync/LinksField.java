package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.render.LinkLinesComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Whom a mob is linked to, from the server's {@link SpearWallComponent} to the client's {@link LinkLinesComponent}.
 * Of each pair only the one with the lower id names the other, so its line is drawn once.
 */
final class LinksField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(SpearWallComponent.class).ifPresent(wall -> {
            var ids = wall.linked.stream().flatMap(other -> other.getComponent(NetIdComponent.class).stream())
                .mapToInt(NetIdComponent::id).filter(id -> id > s.id).toArray();
            if (ids.length > 0) s.links = ids;
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.links == null) e.removeComponent(LinkLinesComponent.class);
        else e.getOrAdd(LinkLinesComponent.class, LinkLinesComponent::new).to = b.links;
    }
}
