package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;

/**
 * {@link NetKind#AREA}: a circle on the floor, {@link Protocol.EntityState#radius} tiles wide.
 */
final class AreaVisuals implements ReplicaVisuals {
    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent(s.radius));
    }
}
