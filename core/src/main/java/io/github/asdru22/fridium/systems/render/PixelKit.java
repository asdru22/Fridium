package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/**
 * What the screens and render systems draw pixel art with, made once by {@link io.github.asdru22.fridium.Main}: the
 * shared {@link SpriteBatch}, a white 1x1 texture stretched and tinted into rectangles, the {@link PixelFont}, and
 * helpers for HUD drawing in window pixels, shadowed text and bars with a {@link Palette#TRAIL trail}. Owns the
 * texture and font, not the batch.
 */
public final class PixelKit implements Disposable {
    private final SpriteBatch batch;
    private final Texture pixel;
    private final PixelFont font = new PixelFont();
    private final Matrix4 screen = new Matrix4();

    public PixelKit(SpriteBatch batch) {
        this.batch = batch;
        var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixel = new Texture(pixmap);
        pixmap.dispose();
    }

    private static float snap(float v, float step) {
        return Math.round(v / step) * step;
    }

    public SpriteBatch batch() {
        return batch;
    }

    /**
     * A white 1x1 texture, to stretch and tint.
     */
    public Texture pixel() {
        return pixel;
    }

    public PixelFont font() {
        return font;
    }

    /**
     * Begins the batch in window pixels, origin at the bottom-left corner, for HUD and text drawn at whole pixels.
     */
    public void beginScreen() {
        batch.setProjectionMatrix(screen.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
        batch.begin();
    }

    /**
     * Fills a rectangle with {@code c}, its alpha scaled by {@code alpha}. Nothing is drawn for an empty rectangle.
     * Leaves the batch's colour changed.
     */
    public void rect(Color c, float alpha, float x, float y, float w, float h) {
        if (w <= 0 || h <= 0) return;
        batch.setColor(c.r, c.g, c.b, c.a * alpha);
        batch.draw(pixel, x, y, w, h);
    }

    /**
     * Draws {@code text} with its baseline-left corner at (x, y), font pixels {@code size} screen pixels wide, in
     * {@code color} over a {@link Palette#SHADOW} copy one font pixel below. Both have their alpha scaled by
     * {@code alpha}. Leaves the batch's colour changed.
     */
    public void text(String text, float x, float y, float size, Color color, float alpha) {
        text(text, x, y, size, color, Palette.SHADOW, alpha);
    }

    /**
     * Like {@link #text(String, float, float, float, Color, float)} with a chosen {@code shadow} colour, e.g.
     * {@link Palette#WHITE_SHADOW} under dark text, where a dark shadow would only smudge it.
     */
    public void text(String text, float x, float y, float size, Color color, Color shadow, float alpha) {
        batch.setColor(shadow.r, shadow.g, shadow.b, shadow.a * alpha);
        font.draw(batch, text, x, y - size, size);
        batch.setColor(color.r, color.g, color.b, color.a * alpha);
        font.draw(batch, text, x, y, size);
    }

    /**
     * Like {@link #text(String, float, float, float, Color, float)}, in italics.
     */
    public void italic(String text, float x, float y, float size, Color color, float alpha) {
        var shadow = Palette.SHADOW;
        batch.setColor(shadow.r, shadow.g, shadow.b, shadow.a * alpha);
        font.drawItalic(batch, text, x, y - size, size);
        batch.setColor(color.r, color.g, color.b, color.a * alpha);
        font.drawItalic(batch, text, x, y, size);
    }

    /**
     * Draws {@code text} in {@code color}, unshadowed, centered across a screen {@code width} window pixels wide, its
     * baseline at {@code y}, font pixels {@code size} screen pixels wide. For menus drawn straight in window pixels.
     * Leaves the batch's colour changed.
     */
    public void centered(String text, Color color, int width, int y, int size) {
        batch.setColor(color);
        font.draw(batch, text, Math.round((width - font.width(text) * size) / 2f), y, size);
    }

    /**
     * Draws a bar whose inside is {@code width} by {@code height} at (x, y): a {@link Palette#OUTLINE} {@code unit}
     * thick around it, the {@code empty} colour behind if not null, the {@link Palette#TRAIL} up to {@code trail} and
     * {@code fill} up to {@code fraction}, both fractions of the width. Widths are rounded to {@code step}, the
     * smallest crisp width, and a fraction above 0 keeps at least one step, so a nearly empty bar never looks empty.
     * Every colour has its alpha scaled by {@code alpha}. Returns the drawn fill width.
     */
    public float bar(float x, float y, float width, float height, float unit, float step, float fraction, float trail,
                     Color empty, Color fill, float alpha) {
        rect(Palette.OUTLINE, alpha, x - unit, y - unit, width + 2 * unit, height + 2 * unit);
        if (empty != null) rect(empty, alpha, x, y, width, height);
        rect(Palette.TRAIL, alpha, x, y, snap(width * trail, step), height);
        float filled = fraction > 0 ? Math.max(step, snap(width * fraction, step)) : 0;
        rect(fill, alpha, x, y, filled, height);
        return filled;
    }

    /**
     * Draws what a shield ({@link io.github.asdru22.fridium.components.combat.AbsorbComponent}) adds to a health bar
     * drawn with {@link #bar}, whose fill came out {@code filled} wide: {@code share} of the width in
     * {@link Palette#ABSORB}, right after the fill, or over its end where the bar has no room left, so it shows at full
     * health too. Nothing for a {@code share} of 0.
     */
    public void absorb(float x, float y, float width, float height, float step, float filled, float share, float alpha) {
        if (share <= 0) return;
        float shield = Math.max(step, snap(width * Math.min(share, 1), step));
        rect(Palette.ABSORB, alpha, x + Math.min(filled, width - shield), y, shield, height);
    }

    @Override
    public void dispose() {
        pixel.dispose();
        font.dispose();
    }
}
