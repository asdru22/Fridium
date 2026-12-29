package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * An {@link AreaIndicatorComponent}'s circle on the ground: its inside in its fill colour, then its 1-pixel outline in
 * its outline colour, both as opaque as its
 * {@link io.github.asdru22.fridium.components.render.AreaReach#opacity}. {@code h} is the
 * height of the ground it lies on. Depth only matters when it is raised. A piece of a circle split over tiles of
 * different heights is drawn only on tile ({@code tileF}, {@code tileG}); a whole one has {@link ShadowQueue#NO_TILE}
 * there.
 */
record IndicatorDraw(float f, float g, float h, AreaIndicatorComponent indicator, float depth, int tileF, int tileG)
    implements WorldDrawable {
    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        // A circle of radius r on the floor spans r * 2 * sqrt(2) tiles across the screen, each 8 pixels wide.
        int width = Math.max(3, Math.round(indicator.area.radius * 2 * (float) Math.sqrt(2) * 2 * Iso.UNIT));
        float opacity = indicator.area.opacity();
        layer(p, p.textures.inside(width), indicator.fill, opacity, GroundTextures::insideAlpha);
        layer(p, p.textures.outline(width), indicator.outline, opacity, GroundTextures::outlineAlpha);
        p.batch.setColor(Color.WHITE);
    }

    /**
     * Draws {@code texture}, whose pixels are as opaque as {@code mask}, centred under the indicator in {@code color}
     * times {@code opacity}; nothing when the colour is clear.
     */
    private void layer(WorldPainter p, Texture texture, Color color, float opacity, GroundTextures.PixelMask mask) {
        if (color.a <= 0) return;
        var screen = p.toScreen(f, g, h);
        float x = screen.x + Iso.SPRITE_CENTER - texture.getWidth() / 2f;
        float y = screen.y + Iso.FEET - texture.getHeight() / 2f;
        if (tileF == ShadowQueue.NO_TILE) {
            p.batch.setColor(color.r, color.g, color.b, color.a * opacity);
            p.batch.draw(texture, p.snap(x), p.snap(y));
        } else {
            p.piece(x, y, texture.getWidth(), texture.getHeight(), Iso.FEET, 0, h, tileF, tileG, color,
                color.a * opacity, mask);
        }
    }
}
