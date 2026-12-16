package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Map;

/**
 * The animations of a character in the {@link SpriteAtlas}: one strip, {@code characters/<look>}, of 8 frames of
 * {@link #FRAME_W} by {@link #FRAME_H} pixels, 2 frames each: front idle at frames 0-1, front attack at 2-3, rear idle
 * at 4-5 and rear attack at 6-7. Rear frames face up-right, front frames down-right; left is mirrored. A new character is
 * a new strip, which {@code Sprites} names for its definition to use. A strip of only 4 frames is a character that never
 * walks or attacks but flinches: front hit at frames 0-1 and rear hit at 2-3, the first of each its idle pose. Frames have no outline: the renderer's shader draws it, so leave a
 * 1-pixel empty border inside each frame for it, which also keeps the outline from reaching the next frame. There are no
 * walk frames, so walking plays the idle frames faster with a 1-pixel hop on every other frame.
 */
public final class CharacterSprites {
    /**
     * Size of one frame in pixels.
     */
    public static final int FRAME_W = 16, FRAME_H = 17;
    /**
     * First frame of each animation in the strip; each has {@link #FRAMES} frames.
     */
    private static final int FRONT_IDLE = 0, FRONT_ATTACK = 2, REAR_IDLE = 4, REAR_ATTACK = 6, FRAMES = 2;

    /**
     * The same for a strip of {@link #HIT_ONLY_FRAMES} frames.
     */
    private static final int HIT_ONLY_FRAMES = 4, FRONT_HIT = 0, REAR_HIT = 2;

    private final SpriteAtlas atlas;

    public CharacterSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
    }

    /**
     * The animations of the character whose strip is {@code look}.
     *
     * A character without a sprite strip is the atlas' {@code missing} sprite in every pose.
     */
    public VisualComponent visual(SpriteRef look) {
        var strip = atlas.region(look);
        if (strip == atlas.missing()) {
            var still = new Animation<>(1f, Array.with(new AtlasSprite(strip)), Animation.PlayMode.LOOP);
            return new VisualComponent(Map.of(
                Action.IDLE, new VisualComponent.Clip(still, still, 0),
                Action.WALK, new VisualComponent.Clip(still, still, 1),
                Action.ATTACK, new VisualComponent.Clip(still, still, 0)
            ), VisualComponent.ACTOR, true);
        }
        if (strip.getRegionWidth() == HIT_ONLY_FRAMES * FRAME_W) return hitOnly(strip);
        return new VisualComponent(Map.of(
            Action.IDLE, new VisualComponent.Clip(frames(strip, FRONT_IDLE, 0.4f, true), frames(strip, REAR_IDLE, 0.4f, true), 0),
            Action.WALK, new VisualComponent.Clip(frames(strip, FRONT_IDLE, 0.15f, true), frames(strip, REAR_IDLE, 0.15f, true), 1),
            Action.ATTACK, new VisualComponent.Clip(frames(strip, FRONT_ATTACK, 0.12f, false), frames(strip, REAR_ATTACK, 0.12f, false), 0)
        ), VisualComponent.ACTOR, true);
    }

    private static VisualComponent hitOnly(AtlasRegion strip) {
        var idle = new VisualComponent.Clip(still(strip, FRONT_HIT), still(strip, REAR_HIT), 0);
        return new VisualComponent(Map.of(
            Action.IDLE, idle,
            Action.HIT, new VisualComponent.Clip(frames(strip, FRONT_HIT, 0.12f, false), frames(strip, REAR_HIT, 0.12f, false), 0)
        ), VisualComponent.ACTOR, true);
    }

    /**
     * The front idle animation of the character whose strip is {@code look}, looping, as menus show it; the
     * {@code missing} sprite without a strip.
     */
    public Animation<AtlasSprite> idle(SpriteRef look) {
        var strip = atlas.region(look);
        if (strip == atlas.missing()) return new Animation<>(1f, Array.with(new AtlasSprite(strip)), Animation.PlayMode.LOOP);
        if (strip.getRegionWidth() == HIT_ONLY_FRAMES * FRAME_W) return still(strip, FRONT_HIT);
        return frames(strip, FRONT_IDLE, 0.4f, true);
    }

    /**
     * The first front idle frame of the character whose strip is {@code look}, as a still picture of it; the
     * {@code missing} sprite without a strip.
     */
    public AtlasRegion still(SpriteRef look) {
        var strip = atlas.region(look);
        if (strip == atlas.missing()) return strip;
        return new AtlasRegion(strip.getTexture(), strip.getRegionX() + FRONT_IDLE * FRAME_W, strip.getRegionY(), FRAME_W, FRAME_H);
    }

    /**
     * The one frame {@code frame} of {@code strip}, held.
     */
    private static Animation<AtlasSprite> still(AtlasRegion strip, int frame) {
        Array<AtlasSprite> sprites = new Array<>(true, 1, AtlasSprite[]::new);
        sprites.add(new AtlasSprite(new AtlasRegion(strip.getTexture(), strip.getRegionX() + frame * FRAME_W, strip.getRegionY(), FRAME_W, FRAME_H)));
        return new Animation<>(1f, sprites, Animation.PlayMode.LOOP);
    }

    private static Animation<AtlasSprite> frames(AtlasRegion strip, int first, float frameDuration, boolean loop) {
        // Typed backing array: Animation.getKeyFrames returns it as AtlasSprite[].
        Array<AtlasSprite> sprites = new Array<>(true, FRAMES, AtlasSprite[]::new);
        for (int i = first; i < first + FRAMES; i++)
            sprites.add(new AtlasSprite(new AtlasRegion(strip.getTexture(), strip.getRegionX() + i * FRAME_W, strip.getRegionY(), FRAME_W, FRAME_H)));
        return new Animation<>(frameDuration, sprites, loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
    }
}
