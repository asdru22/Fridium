package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.components.physics.TransformComponent;

/**
 * An entity's or a level block's sprite at {@code time} into {@code animation}, raised by {@code bob} game pixels on
 * odd frames, mirrored when {@code flip}, flashed toward white by {@code flash} and outlined when {@code outlined}.
 */
record SpriteDraw(TransformComponent transform, Animation<AtlasSprite> animation, float bob, boolean flip, float time,
                  int layer, float depth, float flash, float alpha, boolean outlined) implements WorldDrawable {
    @Override
    public void draw(WorldPainter p) {
        // Looping is decided by each animation's PlayMode: one-shot clips use NORMAL and hold their last frame.
        int frame = animation.getKeyFrameIndex(time);
        var sprite = animation.getKeyFrames()[frame];
        p.sprite(flash, outlined ? sprite.getTexture() : null);
        sprite.setFlip(flip, false);
        var screen = p.toScreen(transform.pos);
        float lift = frame % 2 == 1 ? bob : 0;
        sprite.setPosition(p.snap(screen.x), p.snap(screen.y + lift));
        // Sprites are shared between entities, so set the alpha on every draw.
        sprite.setAlpha(alpha);
        sprite.draw(p.batch);
    }
}
