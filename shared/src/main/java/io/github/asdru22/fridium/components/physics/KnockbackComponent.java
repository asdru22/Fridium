package io.github.asdru22.fridium.components.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * A horizontal push that slows down exponentially. A push of {@code distance} tiles starts at
 * {@code distance * FRICTION} tiles per second, so the entity slides exactly that far, at any frame rate.
 * It moves the {@link TransformComponent} directly, so it works on entities without {@link VelocityComponent} and is not overwritten
 * by movement input. Walls stop it along the blocked axis.
 */
public final class KnockbackComponent implements Component {
    public static final float FRICTION = 12;
    private static final float STOP_SPEED = 0.01f;

    private final Vector2 velocity = new Vector2();

    /**
     * Replaces the current push instead of adding to it, so quick repeated hits never fling the target.
     */
    public void push(Vector2 direction, float distance) {
        if (direction.isZero() || distance <= 0) return;
        velocity.set(direction).nor().scl(distance * FRICTION);
    }

    public boolean active() {
        return !velocity.isZero();
    }

    public void step(Vector3 pos, Hitbox body, float delta, Level level) {
        if (!active()) return;
        // Exact integral of v * e^(-kt) over the frame.
        float decay = (float) Math.exp(-FRICTION * delta);
        float travel = (1 - decay) / FRICTION;
        int blocked = Collision.slide(level, body, pos, velocity.x * travel, velocity.y * travel);
        if ((blocked & 1) != 0) velocity.x = 0;
        if ((blocked & 2) != 0) velocity.y = 0;
        velocity.scl(decay);
        if (velocity.len2() < STOP_SPEED * STOP_SPEED) velocity.setZero();
    }
}
