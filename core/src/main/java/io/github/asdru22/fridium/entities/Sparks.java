package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.ParticleComponent;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * Client-side sparks of light, as {@link ParticleComponent} entities that
 * {@link io.github.asdru22.fridium.systems.render.ParticleSystem} moves and draws, in the colours of the laser bolt from
 * {@link LaserLook}. Each spawns entities: call outside iteration.
 */
public final class Sparks {
    private static final Color[] COLORS = {
        LaserLook.CORE_COLOR,
        LaserLook.GLOW_COLOR,
        new Color(0.55f, 0.95f, 1f, 1f)};
    /**
     * Tiles from a projectile's position up to where its sprite's middle is drawn, {@link Iso#FEET} pixels higher.
     */
    private static final float SPRITE_LIFT = Iso.FEET / (2 * Iso.UNIT);

    private Sparks() {
    }

    /**
     * A flash of sparks where a laser bolt at {@code pos} leaves its shooter, spraying forward along {@code dir}, the
     * bolt's unit vector on the f and g axes, with a few flying back and to the sides.
     */
    public static void muzzle(World world, Vector3 pos, Vector2 dir, RandomGenerator rng) {
        float forward = MathUtils.atan2(dir.y, dir.x);
        int count = 10 + rng.nextInt(5);
        for (int i = 0; i < count; i++) {
            boolean spray = i < count * 2 / 3;
            // Most in a cone 35 degrees to either side of the shot, the rest anywhere around.
            float angle = spray
                ? forward + (rng.nextFloat() - 0.5f) * 70 * MathUtils.degRad
                : rng.nextFloat() * MathUtils.PI2;
            float speed = spray ? 4 + rng.nextFloat() * 5 : 1 + rng.nextFloat() * 2;
            var start = new Vector3(pos.x, pos.y, pos.z + SPRITE_LIFT);
            var vel = new Vector3(MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed,
                1 + rng.nextFloat() * 4);
            var color = COLORS[rng.nextInt(COLORS.length)];
            world.spawn().addComponent(ParticleComponent.class,
                new ParticleComponent(start, vel, color, rng.nextInt(4) == 0 ? 2 : 1, 0.15f + rng.nextFloat() * 0.25f));
        }
    }
}
