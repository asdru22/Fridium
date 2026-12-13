package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Updates {@link HealthBarComponent}s and draws them under their entity's feet: a dark outline, the lost-health trail and the
 * remaining health. An entity counts as hovered while the cursor is over its sprite. Bars are drawn on top of sprites,
 * so where a bar covers the player (the {@link CameraTargetComponent}) it turns see-through instead of hiding them. Add it
 * after {@link RenderSystem}.
 */
public final class HealthBarSystem implements GameSystem, Disposable {
	private static final Color OUTLINE = new Color(0.08f, 0.05f, 0.1f, 0.85f);
	private static final Color TRAIL = new Color(1f, 0.92f, 0.7f, 1f);
	private static final Color FILL = new Color(0.86f, 0.2f, 0.22f, 1f);
	/** Inner size of the bar, in game pixels; the outline adds 1 on each side. */
	private static final float WIDTH = 12;
	private static final float HEIGHT = 2;
	/** Game pixels between the bottom of the sprite and the top of the bar's outline. Raise to tuck it under the feet. */
	private static final float OFFSET = 0;
	/** Opacity of a bar that covers the player. */
	private static final float OVER_PLAYER_ALPHA = 0.35f;
	/** The visible part of a 16x16 sprite, in game pixels from its bottom-left corner: for hovering and covering. */
	private static final float BODY_LEFT = 3, BODY_RIGHT = 13, BODY_BOTTOM = 0, BODY_TOP = 15;

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final Texture pixel;
	private final Vector3 cursor = new Vector3();
	private final Vector2 screen = new Vector2();
	private final Rectangle barRect = new Rectangle();
	private final Rectangle playerRect = new Rectangle();
	private boolean hasPlayer;

	public HealthBarSystem(SpriteBatch batch, Viewport viewport) {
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
		viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
		float scale = Iso.scale(viewport);

		hasPlayer = false;
		world.each(CameraTargetComponent.class, TransformComponent.class, (c, t) -> {
			Iso.toScreen(t.pos, screen);
			playerRect.set(screen.x + BODY_LEFT, screen.y + BODY_BOTTOM, BODY_RIGHT - BODY_LEFT, BODY_TOP - BODY_BOTTOM);
			hasPlayer = true;
		});

		viewport.apply();
		batch.setProjectionMatrix(viewport.getCamera().combined);
		batch.begin();
		world.eachEntity(HealthBarComponent.class, TransformComponent.class, (e, bar, t) -> {
			var health = e.getComponent(HealthComponent.class);
			if (health.isEmpty()) return;
			float fraction = health.get().fraction();
			Iso.toScreen(t.pos, screen);
			float dx = cursor.x - screen.x, dy = cursor.y - screen.y;
			boolean hovered = dx >= BODY_LEFT && dx <= BODY_RIGHT && dy >= BODY_BOTTOM && dy <= BODY_TOP;
			bar.update(delta, hovered, fraction);
			if (bar.alpha() <= 0) return;

			// While dying the bar stays up, drains to empty and fades with the body.
			var dying = e.getComponent(DyingComponent.class);
			if (dying.isPresent() && !dying.get().visible()) return;

			float x = Iso.snap(screen.x + Iso.SPRITE_CENTER - WIDTH / 2, scale);
			float y = Iso.snap(screen.y - OFFSET - HEIGHT - 1, scale);
			barRect.set(x - 1, y - 1, WIDTH + 2, HEIGHT + 2);
			boolean overPlayer = hasPlayer && barRect.overlaps(playerRect);
			float a = bar.alpha() * dying.map(DyingComponent::alpha).orElse(1f) * (overPlayer ? OVER_PLAYER_ALPHA : 1);

			draw(OUTLINE, a, x - 1, y - 1, WIDTH + 2, HEIGHT + 2);
			draw(TRAIL, a, x, y, Iso.snap(WIDTH * bar.trail(), scale), HEIGHT);
			// Keep a sliver while alive, so a nearly dead enemy never looks dead.
			float fill = fraction > 0 ? Math.max(1 / scale, Iso.snap(WIDTH * fraction, scale)) : 0;
			draw(FILL, a, x, y, fill, HEIGHT);
		});
		batch.end();
		batch.setColor(Color.WHITE);
	}

	private void draw(Color c, float alpha, float x, float y, float w, float h) {
		if (w <= 0) return;
		batch.setColor(c.r, c.g, c.b, c.a * alpha);
		batch.draw(pixel, x, y, w, h);
	}

	@Override
	public void dispose() {
		pixel.dispose();
	}
}
