package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * An arrow, on its own entity with a {@link io.github.asdru22.fridium.components.physics.TransformComponent}, a {@link io.github.asdru22.fridium.components.physics.VelocityComponent} and {@link io.github.asdru22.fridium.components.physics.GravityComponent}. In flight it hits the
 * first entity with {@link HealthComponent} it touches, other than its shooter. When it reaches the floor it sticks there for
 * a moment, then disappears. {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} handles both.
 */
public final class ProjectileComponent implements Component {
    public final Entity shooter;
    /**
     * Unit vector of the flight direction, on the f and g axes.
     */
    public final Vector2 dir;
    public final float knockback;
    /**
     * Fixed hit this arrow deals, such as an ability's; null to roll the shooter's own attack, with crits.
     */
    public final Hit hit;
    /**
     * Seconds stuck in the floor; negative while flying.
     */
    public float stuck = -1;

    public ProjectileComponent(Entity shooter, Vector2 dir, float knockback, Hit hit) {
        this.shooter = shooter;
        this.dir = dir;
        this.knockback = knockback;
        this.hit = hit;
    }

    public boolean flying() {
        return stuck < 0;
    }
}
