package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * How a hero moves: walking, jumping, gravity and collision with the {@link Ground}. The server runs it split across
 * its systems ({@link #steer} in player input, the dash in between, {@link #integrate} in physics); the client's
 * prediction runs the same steps in the same order through {@link #step}. Both sides call this code, so they agree by
 * construction: change movement here, never in one system only.
 */
public final class Movement {
    private Movement() {
    }

    /**
     * Applies one input: walks along (moveF, moveG), a unit vector or zero, by setting the horizontal velocity, and
     * jumps if {@code jump}, a new press of the button: from the ground, or in the air while {@code air} leaves one of
     * its {@link Params#airJumps}. Standing on the ground gives them all back.
     */
    public static void steer(Ground level, Vector3 pos, Vector3 vel, float moveF, float moveG, boolean jump,
                             AirJumps air, Params p) {
        vel.x = moveF * p.speed();
        vel.y = moveG * p.speed();
        boolean grounded = Collision.onGround(level, p.body(), pos);
        if (grounded) air.used = 0;
        if (!jump || p.jumpSpeed() <= 0) return;
        if (!grounded) {
            if (air.used >= p.airJumps()) return;
            air.used++;
        }
        vel.z = p.jumpSpeed();
    }

    /**
     * Pulls the velocity down by {@code gravity}, then moves through the level with {@link Collision#move}. One that
     * {@code falls} drops off edges; one that does not sticks to the ground.
     */
    public static void integrate(Ground level, Hitbox body, Vector3 pos, Vector3 vel, float dt, float gravity,
                                 boolean falls) {
        vel.z -= gravity * dt;
        Collision.move(level, body, pos, vel, dt, falls);
    }

    /**
     * One full step of {@code dt} seconds, in the server's order: {@link #steer}, then a dash's horizontal velocity
     * if {@code dash} is not null, then {@link #integrate}.
     */
    public static void step(Ground level, Vector3 pos, Vector3 vel, float moveF, float moveG, boolean jump,
                            AirJumps air, Vector2 dash, float dt, Params p) {
        steer(level, pos, vel, moveF, moveG, jump, air, p);
        if (dash != null) {
            vel.x = dash.x;
            vel.y = dash.y;
        }
        integrate(level, p.body(), pos, vel, dt, p.gravity(), true);
    }

    /**
     * What an entity moves with, in tiles per second and tiles per second squared; 0 for a part it lacks.
     * {@link io.github.asdru22.fridium.components.physics.Movers#of} reads them off one.
     *
     * @param airJumps jumps it may make in the air before it lands again
     * @param body     what has to fit where it goes
     */
    public record Params(float speed, float jumpSpeed, int airJumps, float gravity, Hitbox body) {
    }
}
