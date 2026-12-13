package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.VisualComponent;

import java.util.Map;

/**
 * The animations of a character in the {@link SpriteSheet}. Each character has one row of 8 cells, 2 frames each:
 * front idle at columns 0-1, front attack at 2-3, rear idle at 4-5 and rear attack at 6-7. Rear frames face up-right,
 * front frames down-right; left is mirrored. A new character is a new row plus an entry in {@link #ROW}. Frames have no
 * outline: the renderer's shader draws it, so leave a 1-pixel empty border inside each cell for it. There are no walk frames, so walking
 * plays the idle frames faster with a 1-pixel hop on every other frame.
 */
public final class CharacterSprites {
    /**
     * Sheet row of each character, by the look name the server sends.
     */
    private static final Map<String, Integer> ROW = Map.of(
        "warrior", 1,
        "archer", 2,
        "orc", 3
    );

    private final SpriteSheet sheet;

    public CharacterSprites(SpriteSheet sheet) {
        this.sheet = sheet;
    }

    /**
     * The animations of the character the server calls {@code look}.
     *
     * @throws IllegalArgumentException if no character has that name
     */
    public VisualComponent visual(String look) {
        Integer row = ROW.get(look);
        if (row == null) throw new IllegalArgumentException("No character sprite named " + look);
        return new VisualComponent(Map.of(
            Action.IDLE, new VisualComponent.Clip(frames(row, 0, 0.4f, true), frames(row, 4, 0.4f, true), 0),
            Action.WALK, new VisualComponent.Clip(frames(row, 0, 0.15f, true), frames(row, 4, 0.15f, true), 1),
            Action.ATTACK, new VisualComponent.Clip(frames(row, 2, 0.12f, false), frames(row, 6, 0.12f, false), 0)
        ), VisualComponent.ACTOR, true);
    }

    private Animation<AtlasSprite> frames(int row, int column, float frameDuration, boolean loop) {
        return new Animation<>(frameDuration,
            Array.with(new AtlasSprite(sheet.cell(column, row)), new AtlasSprite(sheet.cell(column + 1, row))),
            loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
    }
}
