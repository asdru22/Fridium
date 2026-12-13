package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.render.DamagePopupComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Updates {@link DamagePopupComponent}s, despawns finished ones and draws them above their target in a
 * {@link PixelFont}: white, or orange with "!" after a crit, and red on the {@link PlayerComponent}, with a soft shadow one font pixel below. Font pixels are whole screen
 * pixels the size of a game pixel, grown by the pop and crit scale, so numbers stay as sharp as the pixel art. Add it
 * after {@link HealthBarSystem} so numbers are on top of sprites and bars.
 */
public final class DamagePopupSystem implements GameSystem {
	private static final Color NORMAL = Color.WHITE;
	private static final Color CRIT = new Color(1f, 0.55f, 0.08f, 1f);
	/** Damage the player takes, crit or not, so it never reads as damage dealt. */
	private static final Color PLAYER = new Color(1f, 0.2f, 0.2f, 1f);
	private static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);
	/** Game pixels between the bottom of the target's sprite and where a popup appears. */
	private static final float START_HEIGHT = 14;
	/** Game pixels a popup lifts when it appears, and rises while fading out. */
	private static final float EMERGE = 8;
	private static final float RISE = 6;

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
		world.eachEntity(DamagePopupComponent.class, (e, p) -> {
			p.update(delta);
			if (p.finished()) world.despawn(e);
		});

		float pixel = Iso.scale(viewport);

		batch.setProjectionMatrix(screenMatrix.setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
		batch.begin();
		world.each(DamagePopupComponent.class, p -> {
			Iso.toScreen(p.anchor, screen);
			viewport.project(window.set(screen.x + Iso.SPRITE_CENTER, screen.y + START_HEIGHT + p.emerge() * EMERGE + p.fade() * RISE, 0));
			var text = p.text();
			var fill = p.target.hasComponent(PlayerComponent.class) ? PLAYER : p.crit() ? CRIT : NORMAL;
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
