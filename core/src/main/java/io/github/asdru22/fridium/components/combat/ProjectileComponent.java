package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;

import java.util.HashSet;
import java.util.Set;

/**
 * A projectile, such as an arrow, on its own entity with a {@link io.github.asdru22.fridium.components.physics.TransformComponent}, a {@link io.github.asdru22.fridium.components.physics.VelocityComponent} and maybe a {@link io.github.asdru22.fridium.components.physics.GravityComponent}. In flight it hits
 * entities with {@link HealthComponent} it touches, other than its shooter: the first one, plus {@link #pierce} more.
 * When it reaches the floor it sticks there for a moment, then disappears.
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} handles both. Spawn through
 * {@link io.github.asdru22.fridium.entities.ProjectileSpawner#spawn}.
 */
public final class ProjectileComponent implements Component {
    public final Entity shooter;
    /**
     * Whose hits the invulnerability frames it grants stop: the shooter, or for one of many from a single cast that
     * cast's entity, so they do not shield targets from the shooter's other attacks.
     */
    public Entity source;
    /**
     * What kind of projectile it is: its look, splash and whether it sticks.
     */
    public final ProjectileDef type;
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
     * Targets it can still fly through, starting at {@link ProjectileDef#pierce}; it despawns on the hit that brings this
     * below 0.
     */
    public int pierce;
    /**
     * Wall bounces it has left, starting at {@link ProjectileDef#bounces}.
     */
    public int bounces;
    /**
     * Tiles along the floor flown since it started or last bounced: it vanishes at {@link ProjectileDef#range}.
     */
    public float flown;
    /**
     * Targets already hit directly, so a piercing projectile hits each once.
     */
    public final Set<Entity> struck = new HashSet<>();
    /**
     * Seconds stuck in the floor; negative while flying.
     */
    public float stuck = -1;

    public ProjectileComponent(Entity shooter, ProjectileDef type, Vector2 dir, float knockback, Hit hit) {
        this.shooter = shooter;
        this.source = shooter;
        this.type = type;
        this.dir = dir;
        this.knockback = knockback;
        this.hit = hit;
        this.pierce = type.pierce();
        this.bounces = type.bounces();
    }

    public boolean flying() {
        return stuck < 0;
    }
}
