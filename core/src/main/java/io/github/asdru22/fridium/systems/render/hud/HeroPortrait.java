package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.looks.CharacterSprites;

/**
 * Client side: a hero idling, as shown out of the world, such as on the room's hero cards and in the inventory.
 */
public final class HeroPortrait {
    /**
     * Size of one frame, in the sprite's own pixels.
     */
    public static final int WIDTH = CharacterSprites.FRAME_W, HEIGHT = CharacterSprites.FRAME_H;

    private final Animation<AtlasSprite> idle;

    public HeroPortrait(CharacterSprites characters, HeroDef hero) {
        idle = characters.idle(hero.look());
    }

    /**
     * Draws the frame {@code time} seconds into the animation, tinted {@code tint}, with its bottom-left corner at
     * {@code x}, {@code y} and {@code scale} batch units per sprite pixel. Leaves the batch's colour white.
     */
    public void draw(Batch batch, float time, float x, float y, float scale, Color tint) {
        batch.setColor(tint);
        batch.draw(idle.getKeyFrame(time), x, y, WIDTH * scale, HEIGHT * scale);
        batch.setColor(Color.WHITE);
    }
}
