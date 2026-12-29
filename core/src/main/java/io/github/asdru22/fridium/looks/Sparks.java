package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.ParticleComponent;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Client-side sparks, as {@link ParticleComponent} entities that
 * {@link io.github.asdru22.fridium.systems.render.world.ParticleSystem} moves and draws, each in a colour picked from
 * the palette its projectile's look passes, such as {@link LightBeamLook#SPARKS}, or its effect's
 * ({@link EffectSparks}). Each spawns entities: call outside iteration.
 */
public final class Sparks {
    /**
     * Tiles from a projectile's position up to where its sprite's middle is drawn, {@link Iso#FEET} pixels higher.
     */
    private static final float SPRITE_LIFT = Iso.FEET / (2 * Iso.UNIT);

    private Sparks() {
    }

    /**
     * A flash of sparks where a projectile at {@code pos} leaves its shooter, spraying forward along {@code dir}, the
     * bolt's unit vector on the f and g axes, with a few flying back and to the sides.
     */
    public static void muzzle(World world, Vector3 pos, Vector2 dir, Color[] colors, RandomGenerator rng) {
        float forward = MathUtils.atan2(dir.y, dir.x);
        int count = 10 + rng.nextInt(5);
        for (int i = 0; i < count; i++) {
            boolean spray = i < count * 2 / 3;
            // Most in a cone 35 degrees to either side of the shot, the rest anywhere around.
            float angle = spray
                ? forward + (rng.nextFloat() - 0.5f) * 70 * MathUtils.degRad
                : rng.nextFloat() * MathUtils.PI2;
            float speed = spray ? 4 + rng.nextFloat() * 5 : 1 + rng.nextFloat() * 2;
            spark(world, pos, angle, speed, 1 + rng.nextFloat() * 4, 0.15f + rng.nextFloat() * 0.25f, colors, rng);
        }
    }

    /**
     * A splash of sparks where a projectile at {@code pos} strikes something, flying along {@code dir}, the bolt's unit
     * vector on the f and g axes: most bounce back off the surface in a wide fan, a few carry on, and they fly higher
     * and live longer than the muzzle flash.
     */
    public static void impact(World world, Vector3 pos, Vector2 dir, Color[] colors, RandomGenerator rng) {
        float back = MathUtils.atan2(-dir.y, -dir.x);
        int count = 14 + rng.nextInt(6);
        for (int i = 0; i < count; i++) {
            boolean rebound = i < count * 3 / 4;
            // Rebounds within 70 degrees to either side of straight back; the rest carry on within 30 of forward.
            float angle = rebound
                ? back + (rng.nextFloat() - 0.5f) * 140 * MathUtils.degRad
                : back + MathUtils.PI + (rng.nextFloat() - 0.5f) * 60 * MathUtils.degRad;
            float speed = rebound ? 2 + rng.nextFloat() * 5 : 1 + rng.nextFloat() * 3;
            spark(world, pos, angle, speed, 2 + rng.nextFloat() * 6, 0.2f + rng.nextFloat() * 0.35f, colors, rng);
        }
    }

    /**
     * A spark or two that rise from somewhere on the body of an actor whose feet are at {@code pos}.
     */
    public static void rise(World world, Vector3 pos, Color[] colors, RandomGenerator rng) {
        int count = 1 + rng.nextInt(2);
        for (int i = 0; i < count; i++) {
            var at = new Vector3(pos.x + (rng.nextFloat() - 0.5f) * 0.5f, pos.y + (rng.nextFloat() - 0.5f) * 0.5f,
                pos.z + rng.nextFloat() * 0.6f);
            spark(world, at, rng.nextFloat() * MathUtils.PI2, rng.nextFloat() * 0.5f, 3 + rng.nextFloat() * 3,
                0.3f + rng.nextFloat() * 0.3f, colors, rng);
        }
    }

    /**
     * One spark at the bolt's drawn height above {@code pos}, flying at {@code angle} on the floor plane at
     * {@code speed} and upward at {@code rise}, both in tiles per second, for {@code life} seconds, in one of
     * {@code colors}.
     */
    private static void spark(World world, Vector3 pos, float angle, float speed, float rise, float life,
                              Color[] colors, RandomGenerator rng) {
        var start = new Vector3(pos.x, pos.y, pos.z + SPRITE_LIFT);
        var vel = new Vector3(MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed, rise);
        var color = colors[rng.nextInt(colors.length)];
        world.spawn().addComponent(ParticleComponent.class,
            new ParticleComponent(start, vel, color, rng.nextInt(4) == 0 ? 2 : 1, life));
    }
}
