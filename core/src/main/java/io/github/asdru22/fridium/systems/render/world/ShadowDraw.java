package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * An entity's shadow, an ellipse {@code width} game pixels wide, {@code lift} and {@code shift} pixels off the sprite
 * anchor. {@code h} is the height of the ground it lies on. Depth only matters when it is raised. A piece of a shadow
 * split over tiles of different heights is drawn only on tile ({@code tileF}, {@code tileG}); a whole one has
 * {@link ShadowQueue#NO_TILE} there.
 */
record ShadowDraw(float f, float g, float h, float lift, float shift, int width, float alpha, float depth,
                  int tileF, int tileG) implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var texture = p.textures.ellipse(width);
        var screen = p.toScreen(f, g, h);
        float x = screen.x + Iso.SPRITE_CENTER + shift - texture.getWidth() / 2f;
        float y = screen.y + lift - texture.getHeight() / 2f;
        if (tileF == ShadowQueue.NO_TILE) {
            p.batch.setColor(0, 0, 0, alpha);
            p.batch.draw(texture, p.snap(x), p.snap(y));
        } else {
            p.piece(x, y, texture.getWidth(), texture.getHeight(), lift, shift, h, tileF, tileG, Color.BLACK, alpha,
                GroundTextures::ellipseAlpha);
        }
        p.batch.setColor(Color.WHITE);
    }
}
