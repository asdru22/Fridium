package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.VisualComponent;

import java.util.Map;

/**
 * The animations of a character in the {@link SpriteAtlas}, under {@code characters/<look>/}: 2 frames each of
 * {@code front_idle}, {@code front_attack}, {@code rear_idle} and {@code rear_attack}. Rear frames face up-right, front
 * frames down-right; left is mirrored. A new character is a new folder named after the look the server sends. Frames have
 * no outline: the renderer's shader draws it, so leave a 1-pixel empty border inside each frame for it. There are no walk
 * frames, so walking plays the idle frames faster with a 1-pixel hop on every other frame.
 */
public final class CharacterSprites {
    private final SpriteAtlas atlas;

    public CharacterSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
    }

    /**
     * The animations of the character the server calls {@code look}.
     *
     * @throws IllegalArgumentException if no character has that name
     */
    public VisualComponent visual(String look) {
        String folder = "characters/" + look + "/";
        return new VisualComponent(Map.of(
            Action.IDLE, new VisualComponent.Clip(frames(folder + "front_idle", 0.4f, true), frames(folder + "rear_idle", 0.4f, true), 0),
            Action.WALK, new VisualComponent.Clip(frames(folder + "front_idle", 0.15f, true), frames(folder + "rear_idle", 0.15f, true), 1),
            Action.ATTACK, new VisualComponent.Clip(frames(folder + "front_attack", 0.12f, false), frames(folder + "rear_attack", 0.12f, false), 0)
        ), VisualComponent.ACTOR, true);
    }

    private Animation<AtlasSprite> frames(String name, float frameDuration, boolean loop) {
        var sprites = new Array<AtlasSprite>();
        for (var frame : atlas.frames(name)) sprites.add(new AtlasSprite(frame));
        return new Animation<>(frameDuration, sprites, loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
    }
}
