package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.render.ParticleComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Moves {@link ParticleComponent}s with gravity, bounces them on the ground and off the sides of raised tiles, despawns finished ones and draws them as squares
 * snapped to screen pixels. Add it after {@link RenderSystem} so particles are on top of sprites.
 */
public final class ParticleSystem implements GameSystem, Disposable {
	private static final float GRAVITY = 25;
	/** Share of vertical speed kept on a bounce, and of horizontal speed kept on each floor contact. */
	private static final float BOUNCE = 0.35f;
	private static final float FLOOR_FRICTION = 0.6f;
	private static final Color[] DUST = {
			new Color(0.95f, 0.91f, 0.82f, 1f),
			new Color(0.66f, 0.62f, 0.64f, 1f),
			new Color(0.36f, 0.32f, 0.38f, 1f)};

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final Texture pixel;
	private final Vector2 screen = new Vector2();
	private final Level level;

	public ParticleSystem(SpriteBatch batch, Viewport viewport, Level level) {
		this.batch = batch;
		this.viewport = viewport;
		this.level = level;
		var pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		pixmap.setColor(Color.WHITE);
		pixmap.fill();
		pixel = new Texture(pixmap);
		pixmap.dispose();
	}

	/** A puff of dust flying out of {@code pos}, where an entity stands. Spawns entities: call outside iteration. */
	public static void deathBurst(World world, Vector3 pos, RandomGenerator rng) {
		int count = 10 + rng.nextInt(5);
		for (int i = 0; i < count; i++) {
			float angle = rng.nextFloat() * MathUtils.PI2;
			float speed = 1 + rng.nextFloat() * 2.5f;
			var start = new Vector3(pos.x, pos.y, pos.z + 0.3f + rng.nextFloat() * 0.8f);
			var vel = new Vector3(MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, 3 + rng.nextFloat() * 5);
			var color = DUST[rng.nextInt(DUST.length)];
			world.spawn().addComponent(ParticleComponent.class,
					new ParticleComponent(start, vel, color, rng.nextInt(4) == 0 ? 2 : 1, 0.5f + rng.nextFloat() * 0.5f));
		}
	}

	/**
	 * A few specks of dust kicked up behind a dashing entity's feet at {@code pos}, flying against {@code dir}, the
	 * dash's unit vector on the f and g axes. Spawns entities: call outside iteration.
	 */
	public static void dashTrail(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
		int count = 2 + rng.nextInt(2);
		for (int i = 0; i < count; i++) {
			// Backward, spread up to 40 degrees to either side.
			float angle = MathUtils.atan2(-dir.y, -dir.x) + (rng.nextFloat() - 0.5f) * 80 * MathUtils.degRad;
			float speed = 1 + rng.nextFloat() * 2;
			var start = new Vector3(pos.x + (rng.nextFloat() - 0.5f) * 0.3f, pos.y + (rng.nextFloat() - 0.5f) * 0.3f,
					pos.z + rng.nextFloat() * 0.2f);
			var vel = new Vector3(MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, 1 + rng.nextFloat() * 3);
			var color = DUST[rng.nextInt(DUST.length)];
			world.spawn().addComponent(ParticleComponent.class,
					new ParticleComponent(start, vel, color, rng.nextInt(5) == 0 ? 2 : 1, 0.25f + rng.nextFloat() * 0.25f));
		}
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(ParticleComponent.class, (e, p) -> {
			p.age += delta;
			if (p.finished()) {
				world.despawn(e);
				return;
			}
			p.vel.z -= GRAVITY * delta;
			float wasZ = p.pos.z;
			p.pos.mulAdd(p.vel, delta);
			float top = level.topAt(p.pos.x, p.pos.y);
			if (p.pos.z >= top) return;
			if (wasZ >= top) {
				p.pos.z = top;
				p.vel.z = -p.vel.z * BOUNCE;
				p.vel.x *= FLOOR_FRICTION;
				p.vel.y *= FLOOR_FRICTION;
			} else {
				// Flew into a side: back out and rebound.
				p.pos.sub(p.vel.x * delta, p.vel.y * delta, 0);
				p.vel.x *= -BOUNCE;
				p.vel.y *= -BOUNCE;
			}
		});

		float scale = Iso.scale(viewport);
		viewport.apply();
		batch.setProjectionMatrix(viewport.getCamera().combined);
		batch.begin();
		world.each(ParticleComponent.class, p -> {
			Iso.toScreen(p.pos, screen);
			batch.setColor(p.color.r, p.color.g, p.color.b, p.color.a * p.alpha());
			batch.draw(pixel, Iso.snap(screen.x + Iso.SPRITE_CENTER - p.size / 2f, scale), Iso.snap(screen.y, scale),
					p.size, p.size);
		});
		batch.end();
		batch.setColor(Color.WHITE);
	}

	@Override
	public void dispose() {
		pixel.dispose();
	}
}
