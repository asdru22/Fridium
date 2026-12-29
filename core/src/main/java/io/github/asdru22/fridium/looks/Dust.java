package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.render.ParticleComponent;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Client-side puffs of dust, as {@link ParticleComponent} entities that
 * {@link io.github.asdru22.fridium.systems.render.world.ParticleSystem} moves and draws. Each spawns entities: call
 * outside iteration.
 */
public final class Dust {
    private static final Color[] COLORS = {
        new Color(0.95f, 0.91f, 0.82f, 1f),
        new Color(0.66f, 0.62f, 0.64f, 1f),
        new Color(0.36f, 0.32f, 0.38f, 1f)};

    private Dust() {
    }

    /**
     * A puff of dust flying out of {@code pos}, where an entity stands.
     */
    public static void deathBurst(World world, Vector3 pos, RandomGenerator rng) {
        int count = 10 + rng.nextInt(5);
        for (int i = 0; i < count; i++) {
            float angle = rng.nextFloat() * MathUtils.PI2;
            float speed = 1 + rng.nextFloat() * 2.5f;
            var start = new Vector3(pos.x, pos.y, pos.z + 0.3f + rng.nextFloat() * 0.8f);
            var vel = new Vector3(MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, 3 + rng.nextFloat() * 5);
            var color = COLORS[rng.nextInt(COLORS.length)];
            world.spawn().addComponent(ParticleComponent.class,
                new ParticleComponent(start, vel, color, rng.nextInt(4) == 0 ? 2 : 1, 0.5f + rng.nextFloat() * 0.5f));
        }
    }

    /**
     * Dust all over the tile at {@code pos}, as high as the pillar that fell there stood.
     */
    public static void collapse(World world, Vector3 pos, RandomGenerator rng) {
        for (int i = 0; i < 4; i++)
            deathBurst(world, new Vector3(pos.x + (rng.nextFloat() - 0.5f) * 0.8f, pos.y + (rng.nextFloat() - 0.5f) * 0.8f,
                pos.z + i * 0.5f), rng);
    }

    /**
     * A few specks of dust kicked up behind a dashing entity's feet at {@code pos}, flying against {@code dir}, the
     * dash's unit vector on the f and g axes.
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
            var color = COLORS[rng.nextInt(COLORS.length)];
            world.spawn().addComponent(ParticleComponent.class,
                new ParticleComponent(start, vel, color, rng.nextInt(5) == 0 ? 2 : 1, 0.25f + rng.nextFloat() * 0.25f));
        }
    }
}
