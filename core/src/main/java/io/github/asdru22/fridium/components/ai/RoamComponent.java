package io.github.asdru22.fridium.components.ai;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a mob that wanders around its spawn point while it has nobody to chase.
 * {@link io.github.asdru22.fridium.systems.ai.RoamSystem} picks where it goes; {@link
 * io.github.asdru22.fridium.systems.ai.ChaseSystem} walks it there. The fields after {@link #radius} are that system's
 * state.
 */
public final class RoamComponent implements Component {
    /**
     * Where it spawned, in tiles; it roams around this point and walks back to it when it strays too far.
     */
    public final Vector3 home;
    /**
     * Tiles from {@link #home} it roams within.
     */
    public final float radius;
    /**
     * The point it walks to; only meaningful while {@link #walking}.
     */
    public final Vector3 destination = new Vector3();
    public boolean walking;
    /**
     * True while it walks back to {@link #home} after straying too far: it ignores foes until home, unless hit.
     */
    public boolean returning;
    /**
     * Seconds to stand still before picking the next point, or, while {@link #walking}, seconds left to get there.
     */
    public float timer;

    public RoamComponent(float f, float g, float z, float radius) {
        this.home = new Vector3(f, g, z);
        this.radius = radius;
    }

    public void walkTo(float f, float g, float seconds) {
        destination.set(f, g, home.z);
        walking = true;
        timer = seconds;
    }

    public void stop(float waitSeconds) {
        walking = false;
        returning = false;
        timer = waitSeconds;
    }
}
