package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoldToUseComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Campfire;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.entities.UiSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;

/**
 * {@link NetKind#CAMPFIRE}: a campfire on the floor. While it burns for the client's player it glows, is on the minimap
 * and works by holding the button; its ashes are only there to be seen.
 */
final class CampfireVisuals implements ReplicaVisuals {
    private final PropSprites props;
    private final UiSprites ui;

    CampfireVisuals(PropSprites props, UiSprites ui) {
        this.props = props;
        this.ui = ui;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(12, Iso.FEET))
            .addComponent(VisualComponent.class, VisualComponent.of(
                new Animation<>(1f, Array.with(new AtlasSprite(props.campfire()))), VisualComponent.ACTOR));
        if (!Campfire.FIRE.equals(s.look)) return;
        e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent())
            .addComponent(HoverTargetComponent.class, new HoverTargetComponent(Campfire.REACH))
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(ui.reviveCursor()))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.CAMPFIRE));
    }
}
