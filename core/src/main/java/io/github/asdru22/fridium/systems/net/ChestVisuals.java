package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * {@link NetKind#CHEST}: a chest standing on the floor.
 */
final class ChestVisuals implements ReplicaVisuals {
    private final PropSprites props;

    ChestVisuals(PropSprites props) {
        this.props = props;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(Chest.REACH))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(12, Iso.FEET))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.CHEST))
            .addComponent(VisualComponent.class,
                VisualComponent.of(new Animation<>(1f, Array.with(new AtlasSprite(props.chest()))), VisualComponent.ACTOR));
    }

    @Override
    public SoundRef departure() {
        return Sounds.LOOT_CHEST;
    }
}
