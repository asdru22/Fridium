package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Draws the {@link PlayerComponent}'s health and mana in the top-left corner of the window: outlined bars with a light trail of
 * what was lost that drains after a short delay, like enemy bars, and "current/max" beside each. Below them, the
 * clicks of the combo in progress, such as "R-L", or the result of the last combo, such as "ARROW RAIN CAST" or, in red, "NOT ENOUGH MANA". Sizes are in game pixels, drawn as whole screen pixels, so the HUD
 * is as sharp as the pixel art. The health bar shakes briefly when the player is hurt, the mana bar when a cast is
 * refused for lack of mana. Add it last, so it is on top of everything.
 */
public final class PlayerHudSystem implements GameSystem, Disposable {
	private static final Color OUTLINE = new Color(0.08f, 0.05f, 0.1f, 0.85f);
	private static final Color TRAIL = new Color(1f, 0.92f, 0.7f, 1f);
	private static final Color TEXT = Color.WHITE;
	private static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);
	private static final Color COMBO = new Color(1f, 0.85f, 0.4f, 1f);
	private static final Color FAILED = new Color(1f, 0.4f, 0.4f, 1f);
	/** Game pixels from the window's top-left corner to the health bar's outline. */
	private static final int MARGIN = 4;
	/** Inner width of the bars, in game pixels; the outline adds 1 on each side. */
	private static final int WIDTH = 48;
	/** Game pixels between a bar's outline and its numbers. */
	private static final int TEXT_GAP = 3;
	/** Game pixels between one bar's outline and the next. */
	private static final int BAR_GAP = 1;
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

	private final Bar health = new Bar(4, new Color(0.25f, 0.12f, 0.15f, 1f),
			new Color(0.86f, 0.2f, 0.22f, 1f), new Color(1f, 0.55f, 0.5f, 1f));
	private final Bar mana = new Bar(3, new Color(0.1f, 0.13f, 0.28f, 1f),
			new Color(0.25f, 0.45f, 0.95f, 1f), new Color(0.6f, 0.78f, 1f, 1f));
	private int denials = -1;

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
		// The first player; after it despawns the bars stay, empty.
		Entity[] found = {null};
		world.eachEntity(PlayerComponent.class, (e, p) -> {
			if (found[0] == null) found[0] = e;
		});
		var player = found[0];
		var h = player == null ? null : player.getComponent(HealthComponent.class).orElse(null);
		var m = player == null ? null : player.getComponent(ManaComponent.class).orElse(null);
		var abilities = player == null ? null : player.getComponent(AbilitiesComponent.class).orElse(null);

		boolean hurt = h != null && health.shown >= 0 && h.fraction() < health.shown;
		health.tick(delta, h == null ? 0 : h.fraction(), h == null ? 0 : h.current(), h == null ? health.max : h.max(), hurt);
		boolean denied = abilities != null && denials >= 0 && abilities.denials != denials;
		if (abilities != null) denials = abilities.denials;
		mana.tick(delta, m == null ? 0 : m.fraction(), m == null ? 0 : m.current(), m == null ? mana.max : m.max(), denied);

		int size = Math.max(1, Math.round(Iso.scale(viewport)));
		int screenH = Gdx.graphics.getHeight();
		batch.setProjectionMatrix(screenMatrix.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), screenH));
		batch.begin();
		int top = screenH - MARGIN * size;
		top = draw(health, top, size) - BAR_GAP * size;
		if (m != null) top = draw(mana, top, size) - BAR_GAP * size;
		if (abilities != null) {
			// The combo in progress, or else the result of the last one.
			boolean inCombo = !abilities.combo.isEmpty();
			String text = inCombo ? String.join("-", abilities.combo.toString().split(""))
					: abilities.messageShown > 0 ? abilities.message : null;
			var color = !inCombo && abilities.messageFailed ? FAILED : COMBO;
			if (text != null) text(color, text, MARGIN * size, top - (PixelFont.HEIGHT + 1) * size, size);
		}
		batch.end();
		batch.setColor(Color.WHITE);
	}

	/** Draws {@code bar} with its outline's top edge at {@code top}; returns the outline's bottom edge. */
	private int draw(Bar bar, int top, int size) {
		int shakeX = bar.shake > 0
				? Math.round((float) Math.sin(bar.shake * 90) * SHAKE * (bar.shake / SHAKE_TIME)) * size : 0;
		int x = MARGIN * size + shakeX;
		int y = top - (bar.height + 2) * size;
		rect(OUTLINE, x, y, (WIDTH + 2) * size, (bar.height + 2) * size);
		int ix = x + size, iy = y + size;
		rect(bar.empty, ix, iy, WIDTH * size, bar.height * size);
		rect(TRAIL, ix, iy, Math.round(WIDTH * bar.trail) * size, bar.height * size);
		// Keep a sliver while above 0, so a nearly empty bar never looks empty.
		int fill = bar.shown > 0 ? Math.max(1, Math.round(WIDTH * bar.shown)) : 0;
		rect(bar.fill, ix, iy, fill * size, bar.height * size);
		// A highlight along the top of the fill, one game pixel tall.
		if (fill > 0) rect(bar.highlight, ix, iy + (bar.height - 1) * size, fill * size, size);

		var text = Math.round(Math.ceil(bar.current)) + "/" + Math.round(bar.max);
		int tx = x + (WIDTH + 2 + TEXT_GAP) * size;
		int ty = y + ((bar.height + 2 - PixelFont.HEIGHT) * size) / 2;
		text(TEXT, text, tx, ty, size);
		return y;
	}

	private void text(Color c, String text, int x, int y, int size) {
		batch.setColor(SHADOW);
		font.draw(batch, text, x, y - size, size);
		batch.setColor(c);
		font.draw(batch, text, x, y, size);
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

	/** One bar's look and its animation state. */
	private static final class Bar {
		final int height;
		final Color empty, fill, highlight;
		float trail = 1;
		float trailDelay;
		/** Fraction shown last frame; negative before the first. */
		float shown = -1;
		float shake;
		double current, max;

		Bar(int height, Color empty, Color fill, Color highlight) {
			this.height = height;
			this.empty = empty;
			this.fill = fill;
			this.highlight = highlight;
		}

		void tick(float delta, float fraction, double current, double max, boolean shakeNow) {
			this.current = current;
			this.max = max;
			shake = Math.max(0, shake - delta);
			if (shakeNow) shake = SHAKE_TIME;
			if (shown >= 0 && fraction < shown) trailDelay = TRAIL_DELAY;
			shown = fraction;
			if (fraction >= trail) {
				trail = fraction;
			} else if (trailDelay > 0) {
				trailDelay = Math.max(0, trailDelay - delta);
			} else {
				trail = Math.max(fraction, trail - TRAIL_SPEED * delta);
			}
		}
	}
}
