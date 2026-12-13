package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.systems.render.PixelFont;

/**
 * Picks how to play: host a game on localhost or join one, as a Warrior or an Archer, with the number keys. Shows why
 * the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
	private static final String[] OPTIONS = {
			"1 HOST AS WARRIOR", "2 HOST AS ARCHER", "3 JOIN AS WARRIOR", "4 JOIN AS ARCHER"};
	private static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
	private static final Color ERROR = new Color(1f, 0.4f, 0.4f, 1f);
	/** Screen pixels per font pixel at the default 720x630 window. */
	private static final int MIN_SIZE = 3;

	private final Main main;
	private final SpriteBatch batch;
	private final String message;
	private final PixelFont font = new PixelFont();
	private final Matrix4 projection = new Matrix4();

	public MenuScreen(Main main, SpriteBatch batch, String message) {
		this.main = main;
		this.batch = batch;
		this.message = message;
	}

	@Override
	public void render(float delta) {
		if (Gdx.input.isKeyJustPressed(Keys.NUM_1)) main.play(true, NetKind.WARRIOR);
		else if (Gdx.input.isKeyJustPressed(Keys.NUM_2)) main.play(true, NetKind.ARCHER);
		else if (Gdx.input.isKeyJustPressed(Keys.NUM_3)) main.play(false, NetKind.WARRIOR);
		else if (Gdx.input.isKeyJustPressed(Keys.NUM_4)) main.play(false, NetKind.ARCHER);
		// Switching screens disposed this one: draw nothing more with it.
		if (main.getScreen() != this) return;

		ScreenUtils.clear(.14f, .15f, .2f, 1f);
		int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
		int size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
		int line = (PixelFont.HEIGHT + 4) * size;
		batch.setProjectionMatrix(projection.setToOrtho2D(0, 0, w, h));
		batch.begin();
		int y = h / 2 + line * 3;
		text("FRIDIUM", TITLE, w, y, size * 2);
		y -= line * 2;
		for (var option : OPTIONS) {
			text(option, Color.WHITE, w, y, size);
			y -= line;
		}
		if (message != null) text(message.toUpperCase(), ERROR, w, y - line, size);
		batch.end();
		batch.setColor(Color.WHITE);
	}

	/** Draws {@code text} centered across a screen {@code w} pixels wide, with its baseline at {@code y}. */
	private void text(String text, Color color, int w, int y, int size) {
		batch.setColor(color);
		font.draw(batch, text, Math.round((w - font.width(text) * size) / 2f), y, size);
	}

	@Override
	public void dispose() {
		font.dispose();
	}
}
