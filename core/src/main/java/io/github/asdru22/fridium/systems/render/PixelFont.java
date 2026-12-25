package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A small pixel font for damage numbers and the HUD, read from {@code font.png}: a 16x16 grid of 8x8 cells holding
 * Latin-1 in order (cell {@code row * 16 + col} is that character): ASCII, plus the accented letters the bundles use
 * (Italian vowels), whose accents take the two rows above the capitals. Capitals sit on cell rows 2..6, so the baseline is one pixel
 * above the cell bottom and descenders use the last row. Glyphs are proportional: each one's width is taken from its
 * leftmost to rightmost opaque column. A character with no glyph draws as {@code ?}. Font pixels are drawn {@code size} screen pixels wide, so the text stays as sharp
 * as the pixel art at any whole-number size.
 */
public final class PixelFont implements Disposable {
    /**
     * Cap height in font pixels.
     */
    public static final int HEIGHT = 5;
    private static final int CELL = 8;
    /**
     * Cell rows below the baseline.
     */
    private static final int DESCENT = 1;
    private static final int SPACING = 1;
    private static final int SPACE_WIDTH = 3;
    /**
     * Font pixels italic text reaches past its {@link #width}: how far its tallest letters lean right.
     */
    public static final int SLANT = 3;
    private static final char FIRST = ' ';
    private static final char LAST = '\u00ff';
    private static final char UNKNOWN = '?';

    private final Texture texture;
    private final TextureRegion[] glyphs = new TextureRegion[LAST - FIRST + 1];
    /**
     * One row of a glyph, reused by {@link #drawItalic}.
     */
    private final TextureRegion slice = new TextureRegion();
    /**
     * Characters already logged as having no glyph.
     */
    private final Set<Character> unknown = new HashSet<>();

    public PixelFont() {
        var pixmap = new Pixmap(Gdx.files.internal("font.png"));
        texture = new Texture(pixmap);
        for (char c = FIRST; c <= LAST; c++) {
            int cx = (c % 16) * CELL, cy = (c / 16) * CELL;
            int left = CELL, right = -1;
            for (int x = 0; x < CELL; x++) {
                for (int y = 0; y < CELL; y++) {
                    if ((pixmap.getPixel(cx + x, cy + y) & 0xff) != 0) {
                        left = Math.min(left, x);
                        right = Math.max(right, x);
                    }
                }
            }
            if (right >= 0) glyphs[c - FIRST] = new TextureRegion(texture, cx + left, cy, right - left + 1, CELL);
            else if (c == ' ') glyphs[c - FIRST] = new TextureRegion(texture, cx, cy, SPACE_WIDTH, CELL);
        }
        pixmap.dispose();
    }

    /**
     * Width of {@code text} in font pixels; multiply by the size for screen pixels.
     */
    public int width(String text) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) w += glyph(text.charAt(i)).getRegionWidth() + SPACING;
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
     * Draws {@code text} with its baseline-left corner at {@code x, y}, in the batch's current color.
     */
    public void draw(SpriteBatch batch, String text, float x, float y, float size) {
        for (int i = 0; i < text.length(); i++) {
            var g = glyph(text.charAt(i));
            batch.draw(g, x, y - DESCENT * size, g.getRegionWidth() * size, CELL * size);
            x += (g.getRegionWidth() + SPACING) * size;
        }
    }

    /**
     * Like {@link #draw}, slanted: every two cell rows up lean one font pixel further right, in whole pixels so the
     * letters stay sharp.
     */
    public void drawItalic(SpriteBatch batch, String text, float x, float y, float size) {
        for (int i = 0; i < text.length(); i++) {
            var g = glyph(text.charAt(i));
            for (int row = 0; row < CELL; row++) {
                slice.setRegion(g, 0, row, g.getRegionWidth(), 1);
                int lean = (CELL - DESCENT - 1 - row) / 2;
                batch.draw(slice, x + lean * size, y + (CELL - DESCENT - 1 - row) * size, g.getRegionWidth() * size, size);
            }
            x += (g.getRegionWidth() + SPACING) * size;
        }
    }

    private TextureRegion glyph(char c) {
        var g = c >= FIRST && c <= LAST ? glyphs[c - FIRST] : null;
        if (g != null) return g;
        if (unknown.add(c)) Log.info("PixelFont", "No pixel glyph for '" + c + "' (U+" + Integer.toHexString(c) + ")");
        return glyphs[UNKNOWN - FIRST];
    }

    @Override
    public void dispose() {
        texture.dispose();
    }
}
