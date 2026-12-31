package io.github.asdru22.fridium.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The pixel font of all text, Pixeloid Sans, read from {@code ui.fnt} and {@code ui.png}, which the {@code packFont}
 * Gradle task draws from {@code fonts/PixeloidSans.ttf}: ASCII and the accented letters of Latin-1. A character with no
 * glyph draws as {@code ?}. A few characters are icons, such as a coin ({@link #isIcon}). Font pixels are drawn {@code size} screen pixels wide, so the text stays as sharp as the
 * pixel art at any whole-number size.
 */
public final class PixelFont implements Disposable {
    /**
     * Cap height in font pixels. Descenders reach 2 below the baseline and accents 2 above the capitals.
     */
    public static final int HEIGHT = 7;
    /**
     * Font pixels from one line's baseline to the next's, at which no letters of the two ever touch.
     */
    public static final int LINE = 11;
    /**
     * Font pixels italic text reaches past its {@link #width}: how far its tallest letters lean right.
     */
    public static final int SLANT = 4;
    /**
     * Empty font pixels after each letter, part of its advance.
     */
    private static final int SPACING = 1;
    private static final char UNKNOWN = '?';
    /**
     * The characters {@code packFont} may give an icon: Unicode's private use area, which no language writes with.
     */
    private static final char FIRST_ICON = '\uE000', LAST_ICON = '\uF8FF';

    private final BitmapFont font = new BitmapFont(Gdx.files.internal("ui.fnt"));
    private final Texture texture = font.getRegion().getTexture();
    /**
     * Font pixels from the top of a line to its baseline.
     */
    private final int base = Math.round(font.getData().ascent + font.getData().capHeight);
    /**
     * Characters already logged as having no glyph.
     */
    private final Set<Character> unknown = new HashSet<>();

    public PixelFont() {
        // So libGDX's widgets draw it too, where they would leave the character out.
        font.getData().missingGlyph = font.getData().getGlyph(UNKNOWN);
    }

    /**
     * The font as libGDX draws it, for its own widgets.
     */
    public BitmapFont bitmap() {
        return font;
    }

    /**
     * Whether {@code c} is an icon, drawn in its own colours whatever the colour of the text around it.
     */
    public static boolean isIcon(int c) {
        return c >= FIRST_ICON && c <= LAST_ICON;
    }

    /**
     * Width of {@code text} in font pixels; multiply by the size for screen pixels.
     */
    public int width(String text) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) w += glyph(text.charAt(i)).xadvance;
        return Math.max(0, w - SPACING);
    }

    /**
     * {@code text} broken between words into lines at most {@code width} font pixels wide; a single wider word gets a
     * line of its own.
     */
    public List<String> wrap(String text, float width) {
        var lines = new ArrayList<String>();
        var current = new StringBuilder();
        for (var word : text.split(" ")) {
            var tried = current.isEmpty() ? word : current + " " + word;
            if (width(tried) > width && !current.isEmpty()) {
                lines.add(current.toString());
                tried = word;
            }
            current.setLength(0);
            current.append(tried);
        }
        lines.add(current.toString());
        return lines;
    }

    /**
     * Draws {@code text} with its baseline-left corner at {@code x, y}, in the batch's current color, its
     * icons in their own.
     */
    public void draw(SpriteBatch batch, String text, float x, float y, float size) {
        draw(batch, text, x, y, size, false);
    }

    /**
     * Like {@link #draw}, but its icons are in the batch's current color as well.
     */
    public void drawShadow(SpriteBatch batch, String text, float x, float y, float size) {
        draw(batch, text, x, y, size, true);
    }

    private void draw(SpriteBatch batch, String text, float x, float y, float size, boolean tintIcons) {
        float color = batch.getPackedColor();
        for (int i = 0; i < text.length(); i++) {
            var g = glyph(text.charAt(i));
            boolean own = !tintIcons && isIcon(g.id);
            if (own) batch.setColor(1, 1, 1, batch.getColor().a);
            rows(batch, g, 0, g.height, x, y, size);
            if (own) batch.setPackedColor(color);
            x += g.xadvance * size;
        }
    }

    /**
     * Like {@link #draw}, slanted: every two rows up from the baseline lean one font pixel further right, in whole
     * pixels so the letters stay sharp.
     */
    public void drawItalic(SpriteBatch batch, String text, float x, float y, float size) {
        for (int i = 0; i < text.length(); i++) {
            var g = glyph(text.charAt(i));
            for (int row = 0; row < g.height; row++) {
                int lean = Math.floorDiv(bottom(g) + g.height - 1 - row, 2);
                rows(batch, g, row, 1, x + lean * size, y, size);
            }
            x += g.xadvance * size;
        }
    }

    /**
     * Draws {@code count} rows of {@code g}'s pixels from {@code first} down, where they stand in a letter whose origin
     * on the baseline is at {@code x, y}.
     */
    private void rows(SpriteBatch batch, BitmapFont.Glyph g, int first, int count, float x, float y, float size) {
        int up = bottom(g) + g.height - first - count;
        batch.draw(texture, x + g.xoffset * size, y + up * size, g.width * size, count * size, g.srcX, g.srcY + first,
            g.width, count, false, false);
    }

    /**
     * Font pixels from the baseline up to {@code g}'s lowest row, negative for a descender.
     */
    private int bottom(BitmapFont.Glyph g) {
        // libGDX counts it from the top of the line, down negative.
        return base + g.yoffset;
    }

    private BitmapFont.Glyph glyph(char c) {
        var g = font.getData().getGlyph(c);
        if (g != null) return g;
        if (unknown.add(c)) Log.info("PixelFont", "No pixel glyph for '" + c + "' (U+" + Integer.toHexString(c) + ")");
        return font.getData().getGlyph(UNKNOWN);
    }

    @Override
    public void dispose() {
        font.dispose();
    }
}
