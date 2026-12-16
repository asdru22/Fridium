package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;

import java.util.Map;

/**
 * {@link NetKind#COIN}: a pile of coins on the floor, spinning through its frames and bobbing up and down.
 */
final class CoinVisuals implements ReplicaVisuals {
    /**
     * Seconds each half of a frame shows: the second half is lifted by {@link #BOB}.
     */
    private static final float FRAME_TIME = 0.15f;
    /**
     * Game pixels the bob lifts the coins.
     */
    private static final float BOB = 1;

    private final Animation<AtlasSprite> spin;

    CoinVisuals(PropSprites props) {
        // Each frame twice: the clip's bob lifts every odd one, so even a single frame bobs.
        var frames = props.coin();
        // Typed backing array: Animation.getKeyFrames returns it as AtlasSprite[].
        var sprites = new AtlasSprite[frames.size * 2];
        for (int i = 0; i < frames.size; i++) {
            sprites[2 * i] = new AtlasSprite(frames.get(i));
            sprites[2 * i + 1] = new AtlasSprite(frames.get(i));
        }
        spin = new Animation<>(FRAME_TIME, new Array<>(sprites), Animation.PlayMode.LOOP);
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(5, Iso.FEET))
            .addComponent(VisualComponent.class, new VisualComponent(
                Map.of(Action.IDLE, new VisualComponent.Clip(spin, spin, BOB)), VisualComponent.ACTOR, false));
    }
}
