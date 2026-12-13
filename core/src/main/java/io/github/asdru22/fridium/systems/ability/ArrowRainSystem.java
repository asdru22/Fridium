package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ArrowSprites;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.input.ShootInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Drops the arrows of each {@link ArrowRainComponent}: each starts {@link #HEIGHT} tiles up, falls at a slight slant and lands
 * on a random spot inside the rain's circle, then {@link ProjectileSystem} lands it like a shot arrow. Ages
 * {@link AreaIndicatorComponent}s, and despawns a rain once its last arrow is down.
 */
public final class ArrowRainSystem implements GameSystem {
	/** Tiles above the floor that arrows start falling from. */
	private static final float HEIGHT = 7;
	/** Downward speed arrows start with, in tiles per second. */
	private static final float FALL_SPEED = 13;
	/** Sideways drift in tiles per second, so arrows come in at a slant, from behind the area as seen on screen. */
	private static final Vector2 DRIFT = new Vector2(-1.2f, -1.2f);
	/** Exponent on the random landing distance: 0.5 is uniform over the circle, 1 crowds the middle hard. */
	private static final double CONVERGENCE = 0.8;
	/** Seconds from an arrow's drop to its landing, under {@link ShootInputSystem#GRAVITY}. */
	private static final float FALL_TIME = (-FALL_SPEED
			+ (float) Math.sqrt(FALL_SPEED * FALL_SPEED + 2 * ShootInputSystem.GRAVITY * HEIGHT))
			/ ShootInputSystem.GRAVITY;

	private final RandomGenerator rng;
	private final ArrowSprites arrows;
	private final List<Drop> drops = new ArrayList<>();

	public ArrowRainSystem(RandomGenerator rng, ArrowSprites arrows) {
		this.rng = rng;
		this.arrows = arrows;
	}

	@Override
	public void update(World world, float delta) {
		world.each(AreaIndicatorComponent.class, a -> a.age += delta);
		world.eachEntity(ArrowRainComponent.class, TransformComponent.class, (e, rain, at) -> {
			if (rain.remaining == 0) {
				rain.linger -= delta;
				if (rain.linger <= 0) world.despawn(e);
				return;
			}
			rain.timer -= delta;
			while (rain.remaining > 0 && rain.timer <= 0) {
				// An exponent of 0.5 would spread the spots evenly over the circle; a higher one gathers them toward the middle.
				float r = rain.radius * (float) Math.pow(rng.nextDouble(), CONVERGENCE);
				float angle = (float) rng.nextDouble() * MathUtils.PI2;
				var offset = new Vector2(MathUtils.cos(angle) * r, MathUtils.sin(angle) * r);
				drops.add(new Drop(rain, at.pos.x + offset.x, at.pos.y + offset.y, offset));
				rain.remaining--;
				rain.timer += rain.interval;
			}
			if (rain.remaining == 0) rain.linger = FALL_TIME + 0.1f;
		});

		for (var d : drops) {
			var start = new Vector3(d.f - DRIFT.x * FALL_TIME, d.g - DRIFT.y * FALL_TIME, PhysicsSystem.FLOOR_H + HEIGHT);
			var vel = new Vector3(DRIFT.x, DRIFT.y, -FALL_SPEED);
			// Push hit targets away from the middle of the area.
			var away = d.offset.isZero(0.01f) ? new Vector2(0, -1) : d.offset.nor();
			ProjectileSystem.spawnArrow(world, arrows, d.rain.shooter, start, vel, away, d.rain.knockback,
					ShootInputSystem.GRAVITY, d.rain.hit);
		}
		drops.clear();
	}

	private record Drop(ArrowRainComponent rain, float f, float g, Vector2 offset) {
	}
}
