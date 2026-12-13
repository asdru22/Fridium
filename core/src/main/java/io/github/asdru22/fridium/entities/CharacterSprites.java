package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.VisualComponent;

import java.util.Map;

/**
 * The animations of a character in the atlas's "entity" regions. Each character has 8 regions, 2 frames each: front
 * idle at 0-1, front attack at 2-3, rear idle at 4-5 and rear attack at 6-7. There are no walk frames, so walking
 * plays the idle frames faster with a 1-pixel hop on every other frame.
 */
public final class CharacterSprites {
    /**
     * Index in the atlas's "entity" regions of each character, by the look name the server sends.
     */
    private static final Map<String, Integer> INDEX = Map.of(
        "warrior", 0,
        "archer", 2,
        "orc", 4
    );

    private final TextureAtlas atlas;

    public CharacterSprites(TextureAtlas atlas) {
        this.atlas = atlas;
    }

    /**
     * The animations of the character the server calls {@code look}.
     *
     * @throws IllegalArgumentException if no character has that name
     */
    public VisualComponent visual(String look) {
        Integer character = INDEX.get(look);
        if (character == null) throw new IllegalArgumentException("No character sprite named " + look);
        int first = character * 8;
        return new VisualComponent(Map.of(
            Action.IDLE, new VisualComponent.Clip(frames(first, 0.4f, true), frames(first + 4, 0.4f, true), 0),
            Action.WALK, new VisualComponent.Clip(frames(first, 0.15f, true), frames(first + 4, 0.15f, true), 1),
            Action.ATTACK, new VisualComponent.Clip(frames(first + 2, 0.12f, false), frames(first + 6, 0.12f, false), 0)
        ), VisualComponent.ACTOR);
    }

    private Animation<AtlasSprite> frames(int index, float frameDuration, boolean loop) {
        var regions = atlas.findRegions("entity");
        return new Animation<>(frameDuration,
            Array.with(new AtlasSprite(regions.get(index)), new AtlasSprite(regions.get(index + 1))),
            loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
    }
}
