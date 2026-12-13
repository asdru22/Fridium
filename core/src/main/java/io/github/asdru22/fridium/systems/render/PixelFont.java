package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

import java.util.Map;

/**
 * A tiny 3x5 pixel font for damage numbers and the HUD: digits, "!", "/", "-" and the combo letters "L" and "R". Each font pixel is drawn as a {@code size}-sized square,
 * so it stays as sharp as the pixel art at any whole-number size.
 */
public final class PixelFont implements Disposable {
	public static final int HEIGHT = 5;
	private static final int SPACING = 1;
	private static final Map<Character, String[]> GLYPHS = Map.ofEntries(
			Map.entry('0', new String[]{"###", "#.#", "#.#", "#.#", "###"}),
			Map.entry('1', new String[]{".#.", "##.", ".#.", ".#.", "###"}),
			Map.entry('2', new String[]{"###", "..#", "###", "#..", "###"}),
			Map.entry('3', new String[]{"###", "..#", ".##", "..#", "###"}),
			Map.entry('4', new String[]{"#.#", "#.#", "###", "..#", "..#"}),
			Map.entry('5', new String[]{"###", "#..", "###", "..#", "###"}),
			Map.entry('6', new String[]{"###", "#..", "###", "#.#", "###"}),
			Map.entry('7', new String[]{"###", "..#", "..#", ".#.", ".#."}),
			Map.entry('8', new String[]{"###", "#.#", "###", "#.#", "###"}),
			Map.entry('9', new String[]{"###", "#.#", "###", "..#", "###"}),
			Map.entry('!', new String[]{"#", "#", "#", ".", "#"}),
			Map.entry('/', new String[]{"..#", "..#", ".#.", "#..", "#.."}),
			Map.entry('-', new String[]{"...", "...", "###", "...", "..."}),
			Map.entry('L', new String[]{"#..", "#..", "#..", "#..", "###"}),
			Map.entry('R', new String[]{"##.", "#.#", "##.", "#.#", "#.#"}));

	private final Texture pixel;

	public PixelFont() {
		var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		pixmap.setColor(Color.WHITE);
		pixmap.fill();
		pixel = new Texture(pixmap);
		pixmap.dispose();
	}

	/** Width of {@code text} in font pixels; multiply by the size for screen pixels. */
	public int width(String text) {
		int w = 0;
		for (int i = 0; i < text.length(); i++) w += glyph(text.charAt(i))[0].length() + SPACING;
		return Math.max(0, w - SPACING);
	}

	/** Draws {@code text} with its bottom-left corner at {@code x, y}, in the batch's current color. */
	public void draw(SpriteBatch batch, String text, float x, float y, int size) {
		for (int i = 0; i < text.length(); i++) {
			var rows = glyph(text.charAt(i));
			for (int r = 0; r < HEIGHT; r++) {
				var row = rows[r];
				for (int c = 0; c < row.length(); c++) {
					if (row.charAt(c) == '#') batch.draw(pixel, x + c * size, y + (HEIGHT - 1 - r) * size, size, size);
				}
			}
			x += (rows[0].length() + SPACING) * size;
		}
	}

	private static String[] glyph(char c) {
		var g = GLYPHS.get(c);
		if (g == null) throw new IllegalArgumentException("No pixel glyph for '" + c + "'");
		return g;
	}

	@Override
	public void dispose() {
		pixel.dispose();
	}
}
