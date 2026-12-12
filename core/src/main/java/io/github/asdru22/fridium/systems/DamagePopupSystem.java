package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.DamagePopup;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Updates {@link DamagePopup}s, despawns finished ones and draws them above their target in a {@link PixelFont}:
 * white, or orange with "!" after a crit, with a soft shadow one font pixel below. Font pixels are whole screen
 * pixels the size of a game pixel, grown by the pop and crit scale, so numbers stay as sharp as the pixel art. Add it
 * after {@link RenderSystem} so numbers are on top.
 */
public final class DamagePopupSystem implements GameSystem {
	private static final Color NORMAL = Color.WHITE;
	private static final Color CRIT = new Color(1f, 0.55f, 0.08f, 1f);
	private static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);
	/** Game pixels between the bottom of the target's sprite and the number. */
	private static final float HEAD_HEIGHT = 19;
	/** Game pixels a popup rises while fading out. */
	private static final float RISE = 8;

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final PixelFont font = new PixelFont();
	private final Matrix4 screenMatrix = new Matrix4();
	private final Vector2 screen = new Vector2();
	private final Vector3 window = new Vector3();

	public DamagePopupSystem(SpriteBatch batch, Viewport viewport) {
		this.batch = batch;
		this.viewport = viewport;
	}

	public void dispose() {
		font.dispose();
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(DamagePopup.class, (e, p) -> {
			p.update(delta);
			if (p.finished()) world.despawn(e);
		});

		float pixel = Iso.scale(viewport);

		batch.setProjectionMatrix(screenMatrix.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
		batch.begin();
		world.each(DamagePopup.class, p -> {
			Iso.toScreen(p.anchor, screen);
			viewport.project(window.set(screen.x + Iso.SPRITE_CENTER, screen.y + HEAD_HEIGHT + p.fade() * RISE, 0));
			var text = p.text();
			var fill = p.crit() ? CRIT : NORMAL;
			float alpha = p.alpha();

			int size = Math.max(1, Math.round(pixel * p.scale()));
			float x = Math.round(window.x - font.width(text) * size / 2f);
			float y = Math.round(window.y - PixelFont.HEIGHT * size / 2f);

			batch.setColor(SHADOW.r, SHADOW.g, SHADOW.b, SHADOW.a * alpha);
			font.draw(batch, text, x, y - size, size);
			batch.setColor(fill.r, fill.g, fill.b, alpha);
			font.draw(batch, text, x, y, size);
		});
		batch.end();
		batch.setColor(Color.WHITE);
	}
}
