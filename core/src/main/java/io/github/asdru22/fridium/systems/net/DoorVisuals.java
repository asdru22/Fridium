package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.inventory.DoorStateComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.entities.UiSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

/**
 * {@link NetKind#DOOR}: a door standing on the floor, named on hover, with who it waits for
 * ({@link io.github.asdru22.fridium.net.sync.StateFields} keeps that up to date).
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
        e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.get(Txt.DOOR_NAME), Door.REACH))
            .addComponent(DoorStateComponent.class, new DoorStateComponent())
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(ui.doorCursor()))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent(BACK))
            // Leans on its wall: a sprite for each side, and not drawn from behind, where its wall hides it.
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.of(s.facing)))
            .addComponent(VisualComponent.class,
                VisualComponent.againstWall(still(props.door(look, true)), still(props.door(look, false)),
                    VisualComponent.ACTOR));
    }

    private static Animation<AtlasSprite> still(TextureAtlas.AtlasRegion region) {
        return new Animation<>(1f, Array.with(new AtlasSprite(region)));
    }
}
