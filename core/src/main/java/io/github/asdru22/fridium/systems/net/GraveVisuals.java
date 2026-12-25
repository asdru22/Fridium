package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.entities.UiSprites;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;

/**
 * {@link NetKind#GRAVE}: a dead hero's grave standing on the floor, which the button works on by holding.
 */
final class GraveVisuals implements ReplicaVisuals {
    private final PropSprites props;
    private final UiSprites ui;

    GraveVisuals(PropSprites props, UiSprites ui) {
        this.props = props;
        this.ui = ui;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(Tombstone.REACH))
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(ui.reviveCursor()))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(10, Iso.FEET))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.GRAVE))
            .addComponent(VisualComponent.class,
                VisualComponent.of(new Animation<>(1f, Array.with(new AtlasSprite(props.grave()))), VisualComponent.ACTOR));
    }
}
