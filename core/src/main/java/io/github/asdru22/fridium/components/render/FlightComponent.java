package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on something only drawn that flies into a {@link FlightTarget} and vanishes there, such as an item the
 * client's own hero picked up or a speck of XP dust.
 * {@link io.github.asdru22.fridium.systems.render.world.FlightSystem} flies it: it takes off with {@link #launch},
 * coasts and slows for {@link #drift} seconds, then homes in on the target, its speed growing by {@link #accel}.
 */
public final class FlightComponent implements Component {
    /**
     * Acceleration toward the target of a picked up item, in tiles per second squared: a quick snap into the hero.
     */
    public static final float SNAP = 40;

    public final FlightTarget target;
    /**
     * Velocity it takes off with, in tiles per second.
     */
    public final Vector3 launch;
    /**
     * Seconds it coasts, slowing down, before it turns toward the target.
     */
    public final float drift;
    /**
     * How fast its speed toward the target grows once it homes in, in tiles per second squared.
     */
    public final float accel;
    /**
     * Run once when it vanishes, whether it reached the target, lost it or gave up; null for nothing. Lets what it
     * stands for count when it gets there, such as coins on the coin counter.
     */
    public Runnable onEnd;
    /**
     * Seconds since it took off.
     */
    public float age;

    public FlightComponent(FlightTarget target, Vector3 launch, float drift, float accel) {
        this.target = target;
        this.launch = launch;
        this.drift = drift;
        this.accel = accel;
    }

    /**
     * Homes in at once with {@link #SNAP}, after taking off with {@code launch}.
     */
    public FlightComponent(FlightTarget target, Vector3 launch) {
        this(target, launch, 0, SNAP);
    }
}
