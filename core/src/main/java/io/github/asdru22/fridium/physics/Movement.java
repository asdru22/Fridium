package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * How a hero moves: walking, jumping, gravity and collision with the {@link Level}. The server runs it split across
 * its systems ({@link #steer} in player input, the dash in between, {@link #integrate} in physics); the client's
 * prediction runs the same steps in the same order through {@link #step}. Both sides call this code, so they agree by
 * construction: change movement here, never in one system only.
 */
public final class Movement {
    private Movement() {
    }

    /**
     * Highest step, in blocks, the entity gets up without a jump on purpose: as high as its {@link HopComponent} hops,
     * else what it walks up, {@link Collision#STEP_UP}. For pathfinding.
     */
    public static float climb(Entity e) {
        return e.getComponent(HopComponent.class).map(HopComponent::maxStep).orElse(Collision.STEP_UP);
    }

    /**
     * Applies one input: walks along (moveF, moveG), a unit vector or zero, by setting the horizontal velocity, and
     * jumps if {@code jump} and standing on the ground.
     */
    public static void steer(Level level, Vector3 pos, Vector3 vel, float moveF, float moveG, boolean jump, Params p) {
        vel.x = moveF * p.speed();
        vel.y = moveG * p.speed();
        if (jump && p.jumpSpeed() > 0 && Collision.onGround(level, pos)) vel.z = p.jumpSpeed();
    }

    /**
     * Pulls the velocity down by {@code gravity}, then moves through the level with {@link Collision#move}. One that
     * {@code falls} drops off edges; one that does not sticks to the ground.
     */
    public static void integrate(Level level, Vector3 pos, Vector3 vel, float dt, float gravity, boolean falls) {
        vel.z -= gravity * dt;
        Collision.move(level, pos, vel, dt, falls);
    }

    /**
     * One full step of {@code dt} seconds, in the server's order: {@link #steer}, then a dash's horizontal velocity
     * if {@code dash} is not null, then {@link #integrate}.
     */
    public static void step(Level level, Vector3 pos, Vector3 vel, float moveF, float moveG, boolean jump,
                            Vector2 dash, float dt, Params p) {
        steer(level, pos, vel, moveF, moveG, jump, p);
        if (dash != null) {
            vel.x = dash.x;
            vel.y = dash.y;
        }
        integrate(level, pos, vel, dt, p.gravity(), true);
    }

    /**
     * What an entity moves with, in tiles per second and tiles per second squared; 0 for a part it lacks.
     */
    public record Params(float speed, float jumpSpeed, float gravity) {
        /**
         * From the entity's {@link WasdMovementComponent}, {@link JumpComponent} and {@link GravityComponent}.
         */
        public static Params of(Entity e) {
            return new Params(
                e.getComponent(WasdMovementComponent.class).map(WasdMovementComponent::speed).orElse(0f),
                e.getComponent(JumpComponent.class).map(JumpComponent::speed).orElse(0f),
                e.getComponent(GravityComponent.class).map(GravityComponent::accel).orElse(0f));
        }
    }
}
