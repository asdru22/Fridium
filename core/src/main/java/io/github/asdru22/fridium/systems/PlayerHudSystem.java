package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.Player;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Draws the {@link Player}'s health in the top-left corner of the window: an outlined bar with a light trail of lost
 * health that drains after a short delay, like enemy bars, and "current/max" beside it. Sizes are in game pixels, drawn
 * as whole screen pixels, so the HUD is as sharp as the pixel art. The bar shakes briefly when the player is hurt.
 * Add it last, so it is on top of everything.
 */
public final class PlayerHudSystem implements GameSystem, Disposable {
	private static final Color OUTLINE = new Color(0.08f, 0.05f, 0.1f, 0.85f);
	private static final Color EMPTY = new Color(0.25f, 0.12f, 0.15f, 1f);
	private static final Color TRAIL = new Color(1f, 0.92f, 0.7f, 1f);
	private static final Color FILL = new Color(0.86f, 0.2f, 0.22f, 1f);
	private static final Color HIGHLIGHT = new Color(1f, 0.55f, 0.5f, 1f);
	private static final Color TEXT = Color.WHITE;
	private static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);
	/** Game pixels from the window's top-left corner to the bar's outline. */
	private static final int MARGIN = 4;
	/** Inner size of the bar, in game pixels; the outline adds 1 on each side. */
	private static final int WIDTH = 48;
	private static final int HEIGHT = 4;
	/** Game pixels between the bar's outline and the numbers. */
	private static final int TEXT_GAP = 3;
	private static final float TRAIL_DELAY = 0.4f;
	/** Fraction of the bar the trail drains per second. */
	private static final float TRAIL_SPEED = 0.6f;
	private static final float SHAKE_TIME = 0.25f;
	/** Largest shake offset, in game pixels. */
	private static final float SHAKE = 2;

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final Texture pixel;
	private final PixelFont font = new PixelFont();
	private final Matrix4 screenMatrix = new Matrix4();

	private float trail = 1;
	private float trailDelay;
	private float shown = -1;
	private float shake;

	public PlayerHudSystem(SpriteBatch batch, Viewport viewport) {
		this.batch = batch;
		this.viewport = viewport;
		var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		pixmap.setColor(Color.WHITE);
		pixmap.fill();
		pixel = new Texture(pixmap);
		pixmap.dispose();
	}

	@Override
	public void update(World world, float delta) {
		// The first player with health; after it despawns the bar stays, empty.
		Health[] found = {null};
		world.each(Player.class, Health.class, (p, h) -> {
			if (found[0] == null) found[0] = h;
		});
		var health = found[0];
		float fraction = health == null ? 0 : health.fraction();
		double current = health == null ? 0 : health.current();
		double max = health == null ? (shown < 0 ? 0 : shown) : health.max();
		tick(delta, fraction);

		int size = Math.max(1, Math.round(Iso.scale(viewport)));
		int screenH = Gdx.graphics.getHeight();
		int shakeX = shake > 0 ? Math.round((float) Math.sin(shake * 90) * SHAKE * (shake / SHAKE_TIME)) * size : 0;
		int x = MARGIN * size + shakeX;
		int top = screenH - MARGIN * size;
		int y = top - (HEIGHT + 2) * size;

		batch.setProjectionMatrix(screenMatrix.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), screenH));
		batch.begin();
		rect(OUTLINE, x, y, (WIDTH + 2) * size, (HEIGHT + 2) * size);
		int ix = x + size, iy = y + size;
		rect(EMPTY, ix, iy, WIDTH * size, HEIGHT * size);
		rect(TRAIL, ix, iy, Math.round(WIDTH * trail) * size, HEIGHT * size);
		// Keep a sliver while alive, so a nearly dead player never looks dead.
		int fill = fraction > 0 ? Math.max(1, Math.round(WIDTH * fraction)) : 0;
		rect(FILL, ix, iy, fill * size, HEIGHT * size);
		// A highlight along the top of the fill, one game pixel tall.
		if (fill > 0) rect(HIGHLIGHT, ix, iy + (HEIGHT - 1) * size, fill * size, size);

		var text = Math.round(Math.ceil(current)) + "/" + Math.round(max);
		int tx = x + (WIDTH + 2 + TEXT_GAP) * size;
		int ty = y + ((HEIGHT + 2 - PixelFont.HEIGHT) * size) / 2;
		batch.setColor(SHADOW);
		font.draw(batch, text, tx, ty - size, size);
		batch.setColor(TEXT);
		font.draw(batch, text, tx, ty, size);
		batch.end();
		batch.setColor(Color.WHITE);
	}

	private void tick(float delta, float fraction) {
		shake = Math.max(0, shake - delta);
		if (shown >= 0 && fraction < shown) {
			shake = SHAKE_TIME;
			trailDelay = TRAIL_DELAY;
		}
		shown = fraction;
		if (fraction >= trail) {
			trail = fraction;
		} else if (trailDelay > 0) {
			trailDelay = Math.max(0, trailDelay - delta);
		} else {
			trail = Math.max(fraction, trail - TRAIL_SPEED * delta);
		}
	}

	private void rect(Color c, float x, float y, float w, float h) {
		if (w <= 0 || h <= 0) return;
		batch.setColor(c);
		batch.draw(pixel, x, y, w, h);
	}

	@Override
	public void dispose() {
		pixel.dispose();
		font.dispose();
	}
}
