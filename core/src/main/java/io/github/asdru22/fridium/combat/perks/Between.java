package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Where two entities stand from each other, for perks that ask about more than the hit itself.
 */
final class Between {
    private Between() {
    }

    /**
     * The way from {@code from} to {@code to} on the f and g axes, in tiles; zero if either is nowhere.
     */
    static Vector2 floor(Entity from, Entity to) {
        var a = from.getComponent(TransformComponent.class);
        var b = to.getComponent(TransformComponent.class);
        if (a.isEmpty() || b.isEmpty()) return new Vector2();
        return new Vector2(b.get().pos.x - a.get().pos.x, b.get().pos.y - a.get().pos.y);
    }
}
