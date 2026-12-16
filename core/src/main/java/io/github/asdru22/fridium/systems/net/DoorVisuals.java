package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.inventory.DoorStateComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

/**
 * {@link NetKind#DOOR}: a door standing on the floor, named on hover, with who it waits for
 * ({@link io.github.asdru22.fridium.net.sync.StateFields} keeps that up to date).
 */
final class DoorVisuals implements ReplicaVisuals {
    private final PropSprites props;

    DoorVisuals(PropSprites props) {
        this.props = props;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.get(Txt.DOOR_NAME), Door.REACH))
            .addComponent(DoorStateComponent.class, new DoorStateComponent())
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(12, Iso.FEET))
            .addComponent(VisualComponent.class,
                VisualComponent.of(new Animation<>(1f, Array.with(new AtlasSprite(props.door()))), VisualComponent.ACTOR));
    }
}
