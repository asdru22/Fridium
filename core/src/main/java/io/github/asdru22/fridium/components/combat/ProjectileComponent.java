package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashSet;
import java.util.Set;

/**
 * A projectile, such as an arrow, on its own entity with a {@link io.github.asdru22.fridium.components.physics.TransformComponent}, a {@link io.github.asdru22.fridium.components.physics.VelocityComponent} and maybe a {@link io.github.asdru22.fridium.components.physics.GravityComponent}. In flight it hits
 * entities with {@link HealthComponent} it touches, other than its shooter: the first one, plus {@link #pierce} more.
 * When it reaches the floor it sticks there for a moment, then disappears.
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} handles both. Spawn through
 * {@link io.github.asdru22.fridium.entities.Projectile#spawn}.
 */
public final class ProjectileComponent implements Component {
    public final Entity shooter;
    /**
     * Unit vector of the flight direction, on the f and g axes.
     */
    public final Vector2 dir;
    public final float knockback;
    /**
     * Fixed hit this projectile deals, such as an ability's; null to roll the shooter's own attack, with crits, for each
     * target.
     */
    public final Hit hit;
    /**
     * Radius in tiles around each target hit where other targets take the same hit; 0 for none.
     */
    public final float splash;
    /**
     * Whether it sticks in the ground or a wall for a moment on reaching it; if not it despawns there at once.
     */
    public final boolean sticks;
    /**
     * Targets it can still fly through; it despawns on the hit that brings this below 0.
     */
    public int pierce;
    /**
     * Targets already hit directly, so a piercing projectile hits each once.
     */
    public final Set<Entity> struck = new HashSet<>();
    /**
     * Seconds stuck in the floor; negative while flying.
     */
    public float stuck = -1;

    public ProjectileComponent(Entity shooter, Vector2 dir, float knockback, Hit hit, int pierce, float splash,
                               boolean sticks) {
        this.shooter = shooter;
        this.dir = dir;
        this.knockback = knockback;
        this.hit = hit;
        this.pierce = pierce;
        this.splash = splash;
        this.sticks = sticks;
    }

    public boolean flying() {
        return stuck < 0;
    }
}
