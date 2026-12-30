package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.render.LightBeamComponent;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;

/**
 * {@link Props#GRAVE}: a light beam over it, in the colour of its dot on the minimap, shows teammates where to go.
 */
final class GravePart implements PropPart {
    /**
     * How tall the beam is, in game pixels: as a legendary item's, to be seen from across the room.
     */
    private static final float BEAM_HEIGHT = 81;
    /**
     * Middle and bottom of the stone in its sprite, in game pixels from the sprite's bottom left corner.
     */
    private static final float STONE_X = 6, STONE_Y = 2;

    @Override
    public void add(Entity e, PropDef def, Protocol.EntityState s) {
        e.addComponent(LightBeamComponent.class,
            new LightBeamComponent(MapMark.prop(def.mark()).color(), BEAM_HEIGHT, STONE_X, STONE_Y));
    }
}
