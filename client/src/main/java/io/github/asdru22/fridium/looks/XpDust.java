package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.FlightComponent;
import io.github.asdru22.fridium.components.render.FlightTarget;
import io.github.asdru22.fridium.components.render.SpeckComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.IntConsumer;
import java.util.random.RandomGenerator;

/**
 * Client side: XP as fairy dust. Twinkling specks rise from a dead mob, float a moment, then drift into the own hero,
 * slowly at first and faster and faster, whatever the distance: moved by
 * {@link io.github.asdru22.fridium.systems.render.world.FlightSystem}, drawn by
 * {@link io.github.asdru22.fridium.systems.render.world.SpeckSystem}. Only a look: the server already gave the XP.
 * Spawns entities: call outside iteration.
 */
public final class XpDust {
    private static final Color[] COLORS = {
        new Color(1f, 0.95f, 0.55f, 1f),
        new Color(1f, 0.8f, 0.3f, 1f),
        new Color(0.75f, 1f, 0.5f, 1f),
        new Color(1f, 1f, 0.9f, 1f)};
    private static final int MIN_SPECKS = 8;
    private static final int MAX_SPECKS = 32;
    /**
     * Tiles around the mob's feet, sideways, the specks start within.
     */
    private static final float SPREAD = 0.35f;
    /**
     * Tiles above the mob's feet the specks start from, up to {@link #HEIGHT_SPREAD} more: around its body.
     */
    private static final float START_H = 0.2f;
    private static final float HEIGHT_SPREAD = 0.7f;
    /**
     * Largest sideways and upward speeds they float off with, in tiles per second.
     */
    private static final float FLOAT_SIDE = 0.8f;
    private static final float FLOAT_UP = 1.2f;
    /**
     * Seconds they float before heading for the hero, plus up to {@link #DRIFT_SPREAD} more, so they leave one by one.
     */
    private static final float DRIFT = 0.35f;
    private static final float DRIFT_SPREAD = 0.5f;
    /**
     * How fast their speed toward the hero grows, in tiles per second squared, plus up to {@link #ACCEL_SPREAD} more:
     * a gentle start that still crosses a level in a couple of seconds.
     */
    private static final float ACCEL = 10;
    private static final float ACCEL_SPREAD = 8;

    private XpDust() {
    }

    /**
     * Dust for {@code xp} XP from a mob whose feet are at {@code at}, flying into {@code hero}: more XP, more specks. Each speck gives {@code landed} its
     * share of the XP when it ends, the shares adding up to {@code xp}.
     */
    public static void spawn(World world, Vector3 at, int xp, Entity hero, RandomGenerator rng,
                             IntConsumer landed) {
        int count = Math.clamp(MIN_SPECKS + xp, MIN_SPECKS, MAX_SPECKS);
        var target = FlightTarget.entity(hero);
        for (int i = 0; i < count; i++) {
            float angle = rng.nextFloat() * MathUtils.PI2;
            float out = rng.nextFloat();
            var launch = new Vector3(MathUtils.cos(angle) * out * FLOAT_SIDE, MathUtils.sin(angle) * out * FLOAT_SIDE,
                rng.nextFloat() * FLOAT_UP);
            float r = rng.nextFloat() * SPREAD;
            var start = new TransformComponent(at.x + MathUtils.cos(angle) * r, at.y + MathUtils.sin(angle) * r,
                at.z + START_H + rng.nextFloat() * HEIGHT_SPREAD);
            var flight = new FlightComponent(target, launch,
                DRIFT + rng.nextFloat() * DRIFT_SPREAD, ACCEL + rng.nextFloat() * ACCEL_SPREAD);
            int share = xp / count + (i < xp % count ? 1 : 0);
            flight.onEnd = () -> landed.accept(share);
            world.spawn()
                .addComponent(TransformComponent.class, start)
                .addComponent(SpeckComponent.class, new SpeckComponent(COLORS[rng.nextInt(COLORS.length)],
                    rng.nextInt(4) == 0 ? 2 : 1, rng.nextFloat() * MathUtils.PI2))
                .addComponent(FlightComponent.class, flight);
        }
    }
}
