package io.github.asdru22.fridium.render;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The files the {@code packFont} Gradle task draws, against what {@link PixelFont} says of them.
 */
class PixelFontTest {
    private final BitmapFontData font = new BitmapFontData(new FileHandle(new File("../assets/ui.fnt")), false);

    @Test
    void sizesAreThoseOfTheFont() {
        assertEquals(PixelFont.HEIGHT, font.capHeight);
        assertEquals(PixelFont.LINE, font.lineHeight);
        for (char c = 'A'; c <= 'Z'; c++) assertEquals(PixelFont.HEIGHT, font.getGlyph(c).height, "height of " + c);
    }

    /**
     * So a counter does not shift as it changes.
     */
    @Test
    void digitsAreEquallyWide() {
        for (char c = '1'; c <= '9'; c++)
            assertEquals(font.getGlyph('0').xadvance, font.getGlyph(c).xadvance, "advance of " + c);
    }

    @Test
    void noLetterLeavesItsLine() {
        for (char c = ' '; c <= 0xff; c++) {
            var glyph = font.getGlyph(c);
            if (glyph == null || glyph.height == 0) continue;
            // Rows from the top of the line, down negative.
            assertTrue(glyph.yoffset >= -PixelFont.LINE && glyph.yoffset + glyph.height <= 0, "rows of " + c);
        }
    }

    @Test
    void coinAndSkillPointAreIconsThatStayInTheirLine() {
        for (char c : new char[]{'\uE000', '\uE001'}) {
            assertTrue(PixelFont.isIcon(c));
            var glyph = font.getGlyph(c);
            assertTrue(glyph.width > 0 && glyph.xadvance > glyph.width, "width of " + Integer.toHexString(c));
            assertTrue(glyph.yoffset >= -PixelFont.LINE && glyph.yoffset + glyph.height <= 0, "rows of " + Integer.toHexString(c));
        }
    }
}
