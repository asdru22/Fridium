package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.ProjectileEnd;
import io.github.asdru22.fridium.combat.ProjectileStrike;
import io.github.asdru22.fridium.combat.WeaponAttack;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A projectile, such as an arrow, on its own entity with a {@link io.github.asdru22.fridium.components.physics.TransformComponent}, a {@link io.github.asdru22.fridium.components.physics.VelocityComponent} and maybe a {@link io.github.asdru22.fridium.components.physics.GravityComponent}. In flight it hits
 * entities with {@link HealthComponent} it touches, other than its shooter: the first one, plus {@link #pierce} more.
 * When it reaches the floor it sticks there for a moment, then disappears.
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} handles both. Spawn through
 * {@link io.github.asdru22.fridium.combat.spawn.ProjectileSpawner#spawn}.
 */
public final class ProjectileComponent implements Component {
    /**
     * Seconds one that sticks usually {@link #stays}.
     */
    private static final float STICK_TIME = 1.2f;
    public final Entity shooter;
    /**
     * Whose hits the invulnerability frames it grants stop: the shooter, or for one of many from a single cast that
     * cast's entity, or for one of an attack made again its own, so they do not shield targets from the shooter's other
     * attacks.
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
     * Fixed hit this projectile deals, such as an ability's; null to roll its {@link #attack}, with crits, for each
     * target, or without one the shooter's own as it lands.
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
     * Times it can still turn to another foe near one it hit, starting at {@link ProjectileDef#jumps}.
     */
    public int jumps;
    /**
     * The foe it turned to and flies at now, or null.
     */
    public Entity goal;
    /**
     * The attack of the shooter's weapon it is of, which it rolls for each target whatever weapon the shooter holds by
     * then; null for one that is of no weapon, or if {@link #hit} says what it deals.
     */
    public WeaponAttack attack;
    /**
     * Tiles along the floor flown since it started or last bounced: it vanishes at {@link ProjectileDef#range}.
     */
    public float flown;
    /**
     * Targets already hit directly, so a piercing projectile hits each once.
     */
    public final Set<Entity> struck = new HashSet<>();
    /**
     * Those to tell where it stops, emptied once they are told; most carry none.
     */
    public final List<ProjectileEnd> ends = new ArrayList<>();
    /**
     * Those to tell whom it hits, each time; most carry none.
     */
    public final List<ProjectileStrike> strikes = new ArrayList<>();
    /**
     * Times what its hit or attack says it deals: above 1 for one made stronger in flight.
     */
    public double power = 1;
    /**
     * Seconds it stays stuck where it lands, if its type {@link ProjectileDef#sticks} at all.
     */
    public float stays = STICK_TIME;
    /**
     * Whether it is one of the arrows of Rain Shots, which skills do more with once they landed
     * ({@link io.github.asdru22.fridium.combat.KeptArrows}).
     */
    public boolean kept;
    /**
     * Whether a {@link #kept} one already gave its hero what walking over it gives.
     */
    public boolean drained;
    /**
     * Whether it flies through everyone, as one that is only there to be seen.
     */
    public boolean harmless;
    /**
     * Whether it strikes foes only and flies past its shooter's own things that wait to be struck
     * ({@link StruckComponent}).
     */
    public boolean foesOnly;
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
        this.jumps = type.jumps();
    }

    public boolean flying() {
        return stuck < 0;
    }
}
