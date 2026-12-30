package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * {@link Props#CAMPFIRE}: its {@link Props#ASHES} are only there to be seen.
 */
final class AshesPart implements PropPart {
    @Override
    public void add(Entity e, PropDef def, Protocol.EntityState s) {
        if (!Props.ASHES.equals(s.names)) return;
        e.removeComponent(HoverTargetComponent.class);
        e.removeComponent(HoldToUseComponent.class);
        e.removeComponent(MapMarkComponent.class);
    }
}
