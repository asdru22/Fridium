package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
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
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;

/**
 * {@link NetKind#CAMPFIRE}: a campfire on the floor. While it burns for the client's player it glows, is on the minimap
 * and works by holding the button; its ashes are only there to be seen.
 */
final class CampfireVisuals implements ReplicaVisuals {
    /**
     * Seconds each frame of the fire is shown.
     */
    private static final float FRAME_TIME = 0.15f;

    private final Animation<AtlasSprite> fire, ashes;
    private final UiSprites ui;

    CampfireVisuals(PropSprites props, UiSprites ui) {
        var frames = props.campfire();
        // Typed backing array: Animation.getKeyFrames returns it as AtlasSprite[].
        var sprites = new AtlasSprite[frames.size];
        for (int i = 0; i < frames.size; i++) sprites[i] = new AtlasSprite(frames.get(i));
        fire = new Animation<>(FRAME_TIME, new Array<>(sprites), Animation.PlayMode.LOOP);
        ashes = new Animation<>(1f, Array.with(new AtlasSprite(props.ashes())));
        this.ui = ui;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        boolean burning = Campfire.FIRE.equals(s.look);
        e.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(12, Iso.FEET))
            .addComponent(VisualComponent.class, VisualComponent.of(burning ? fire : ashes, VisualComponent.ACTOR));
        if (!burning) return;
        e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent())
            .addComponent(HoverTargetComponent.class, new HoverTargetComponent(Campfire.REACH))
            .addComponent(HoldToUseComponent.class, new HoldToUseComponent(ui.campfireCursor()))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.CAMPFIRE));
    }
}
