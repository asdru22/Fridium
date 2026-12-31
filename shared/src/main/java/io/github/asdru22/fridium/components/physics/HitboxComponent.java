package io.github.asdru22.fridium.components.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * How large the body of an entity is: what every attack and range measures to. On both sides: a client works it out from
 * the size it is told to draw.
 */
public record HitboxComponent(Hitbox hitbox) implements Component {
    /**
     * That of {@code e}; {@link Hitbox#ACTOR} for one that says nothing.
     */
    public static Hitbox of(Entity e) {
        return e.getComponent(HitboxComponent.class).map(HitboxComponent::hitbox).orElse(Hitbox.ACTOR);
    }

    /**
     * The middle of the body of {@code e} standing at {@code feet}: where its own attacks are measured from.
     */
    public static Vector3 middle(Entity e, Vector3 feet) {
        return of(e).middle(feet);
    }
}
