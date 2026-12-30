package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.inventory.CoinAmountComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoverBobComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.PropSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.Map;

/**
 * {@link NetKind#COIN}: a pile of coins on the floor, drawn as one coin bobbing up and down in place.
 */
final class CoinVisuals implements ReplicaVisuals {
    /**
     * Seconds each frame of the spin shows.
     */
    private static final float FRAME_TIME = 0.1f;
    /**
     * Width in pixels of the coin sprite, drawn from its left edge, so its shadow is shifted to its centre.
     */
    private static final float SPRITE_SIZE = 11;
    /**
     * Game pixels the coin floats above the floor, enough that it clears its shadow even at the low end of its bob.
     */
    private static final float FLOAT_HEIGHT = 5;
    /**
     * Game pixels the coin rises and sinks around that height, and seconds per full bob.
     */
    private static final float BOB_PIXELS = 1.5f, BOB_PERIOD = 1.6f;

    private final Animation<AtlasSprite> spin;

    CoinVisuals(PropSprites props) {
        var frames = props.coin();
        // Typed backing array: Animation.getKeyFrames returns it as AtlasSprite[].
        var sprites = new AtlasSprite[frames.size];
        for (int i = 0; i < frames.size; i++) sprites[i] = new AtlasSprite(frames.get(i));
        spin = new Animation<>(FRAME_TIME, new Array<>(sprites), Animation.PlayMode.LOOP);
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(CoinAmountComponent.class, new CoinAmountComponent())
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(7, Iso.FEET, (SPRITE_SIZE - 2 * Iso.SPRITE_CENTER) / 2))
            .addComponent(HoverBobComponent.class, new HoverBobComponent(FLOAT_HEIGHT, BOB_PIXELS, BOB_PERIOD))
            .addComponent(VisualComponent.class, new VisualComponent(
                Map.of(Action.IDLE, new VisualComponent.Clip(spin, spin, 0)), VisualComponent.ACTOR, false));
    }

    @Override
    public SoundRef arrival(String look) {
        return Sounds.LOOT_COIN_DROP;
    }
}
