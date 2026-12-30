package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.looks.PropSprites;
import io.github.asdru22.fridium.looks.UiSprites;
import io.github.asdru22.fridium.net.Protocol;

/**
 * {@link Props#DOOR}: a side for each way it may lean on its wall, who it waits for and whether a fight shuts it
 * ({@link io.github.asdru22.fridium.net.sync.StateFields} keeps both up to date). It has no name: its look, the
 * {@link DoorLook} it names, says the way. While a fight shuts it, or it waits for a player, it is drawn
 * {@link DoorLook#shut} and has the locked cursor.
 */
final class DoorPart implements PropPart {
    /**
     * Its art stands on the edge of its tile against the wall, so it sorts there: just short of the tile's far corner,
     * to stay after the wall block behind. A hero between it and the tile's center is then drawn in front.
     */
    private static final float BACK = 0.49f;

    private final PropSprites props;
    private final UiSprites ui;

    DoorPart(PropSprites props, UiSprites ui) {
        this.props = props;
        this.ui = ui;
    }

    @Override
    public void add(Entity e, PropDef def, Protocol.EntityState s) {
        var look = DoorLook.named(s.names);
        var state = new DoorStateComponent();
        var cursor = ui.cursor(def.hold().cursor());
        e.addComponent(DoorStateComponent.class, state)
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(
                () -> look == DoorLook.GATE || state.locked() ? ui.lockedDoorCursor() : cursor))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent(BACK))
            // Leans on its wall: a sprite for each side, and not drawn from behind, where its wall hides it.
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.of(s.facing)))
            .addComponent(VisualComponent.class,
                VisualComponent.againstWall(side(look, true, state), side(look, false, state), VisualComponent.ACTOR));
    }

    private Animation<AtlasSprite> side(DoorLook look, boolean right, DoorStateComponent state) {
        return new DoorFrames<>(state, Array.with(new AtlasSprite(props.door(look.open(), right)),
            new AtlasSprite(props.door(look.shut(), right))));
    }
}
