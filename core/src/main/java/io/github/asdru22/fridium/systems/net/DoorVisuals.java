package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.entities.UiSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;

/**
 * {@link NetKind#DOOR}: a door standing on the floor, hovered for the hold cursor, with who it waits for and whether a
 * fight shuts it ({@link io.github.asdru22.fridium.net.sync.StateFields} keeps both up to date). It has no name: its
 * look says the way. While shut it is drawn as a {@link DoorLook#GATE}, barred. Barred,
 * or waiting for a player, it has the locked cursor.
 */
final class DoorVisuals implements ReplicaVisuals {
    /**
     * Its art stands on the edge of its tile against the wall, so it sorts there: just short of the tile's far corner,
     * to stay after the wall block behind. A hero between it and the tile's center is then drawn in front.
     */
    private static final float BACK = 0.49f;

    private final PropSprites props;
    private final UiSprites ui;

    DoorVisuals(PropSprites props, UiSprites ui) {
        this.props = props;
        this.ui = ui;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var look = DoorLook.named(s.look);
        var state = new DoorStateComponent();
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(Door.REACH))
            .addComponent(DoorStateComponent.class, state)
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(
                () -> look == DoorLook.GATE || state.locked() ? ui.lockedDoorCursor() : ui.doorCursor()))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent(BACK))
            // Leans on its wall: a sprite for each side, and not drawn from behind, where its wall hides it.
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.of(s.facing)))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.DOOR))
            .addComponent(VisualComponent.class,
                VisualComponent.againstWall(side(look, true, state), side(look, false, state), VisualComponent.ACTOR));
    }

    private Animation<AtlasSprite> side(DoorLook look, boolean right, DoorStateComponent state) {
        return new DoorFrames<>(state, Array.with(new AtlasSprite(props.door(look, right)),
            new AtlasSprite(props.door(DoorLook.GATE, right))));
    }
}
