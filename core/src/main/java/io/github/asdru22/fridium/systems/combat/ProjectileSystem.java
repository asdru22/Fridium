package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ImpactComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Lands {@link ProjectileComponent}s. {@link PhysicsSystem} moves them by their {@link VelocityComponent} and {@link GravityComponent}; here a
 * flying projectile hits each living, vulnerable entity with {@link HealthComponent} it
 * overlaps, other than its shooter and the shooter's allies, which it flies through, through {@link HitResolver#land}
 * with its fixed hit or the shooter's damage and crit
 * roll. It flies on through {@link ProjectileComponent#pierce} targets and despawns on the next; each target it hits
 * also lands the same hit on others within {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#splash} tiles, pushed away from the impact. A
 * projectile that reaches the ground, or flies into a wall or the side of a raised tile, sticks there for
 * {@link #STICK_TIME} seconds without splashing, then despawns; one that does not {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#sticks}
 * despawns there at once. One with {@link ProjectileComponent#bounces} left bounces off a wall or side instead,
 * one without gravity despawns if it leaves the level, and one with a
 * {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#range} once it flew that far. Each target struck and each ground or wall reached spawns an {@link ImpactComponent}, so clients
 * can show it. Add it after {@link PhysicsSystem}.
 */
public final class ProjectileSystem implements GameSystem {
    /**
     * How wide a target counts as, in tiles, plus the arrow's own width.
     */
    private static final float HIT_RADIUS = 0.35f;
    private static final float STICK_TIME = 1.2f;
    /**
     * How tall a target counts as, in tiles above its feet: arrows passing higher miss, like ones falling from the sky.
     */
    private static final float HIT_HEIGHT = 1.5f;

    private final RandomGenerator rng;
    private final Level level;
    /**
     * Impacts found this tick, spawned once iteration ends.
     */
    private final List<ImpactComponent> impacts = new ArrayList<>();

    private final HitResolver hits;

    public ProjectileSystem(RandomGenerator rng, Level level, HitResolver hits) {
        this.rng = rng;
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (arrow, p, at) -> {
            if (!p.flying()) {
                p.stuck += delta;
                if (p.stuck >= STICK_TIME) world.despawn(arrow);
                return;
            }
            // Without gravity it may fly level or upward, so past the edge of the level nothing would ever stop it.
            if (p.type.gravity() == 0 && !level.inside(Level.tile(at.pos.x), Level.tile(at.pos.y))) {
                world.despawn(arrow);
                return;
            }
            p.flown += arrow.getComponent(VelocityComponent.class).map(v -> Vector2.len(v.v.x, v.v.y)).orElse(0f) * delta;
            if (!reachBlock(world, arrow, p, at, delta)) strike(world, arrow, p, at);
            if (p.type.range() > 0 && p.flown >= p.type.range()) world.despawn(arrow);
        });
        // Spawned after the loop: spawning adds to the entity list being iterated.
        for (var impact : impacts) world.spawn().addComponent(ImpactComponent.class, impact);
        impacts.clear();
    }

    /**
     * Whether the flying {@code arrow} is inside a block, in which case it lands on its top, bounces off its side or
     * sticks in it (or despawns where it cannot stick).
     */
    private boolean reachBlock(World world, Entity arrow, ProjectileComponent p, TransformComponent at, float delta) {
        // Arrows fly over walls lower than them, unlike actors, which no wall lets through. A sealed tile, such
        // as a barrier, reaches up forever, so they always fly into its side.
        boolean sealed = level.sealedAt(at.pos.x, at.pos.y);
        // Under a floating block it flies on, until it hits the block or the floor.
        float top = sealed ? Float.POSITIVE_INFINITY : level.blockTopAt(at.pos.x, at.pos.y, at.pos.z);
        if (Float.isNaN(top)) return false;
        // Where it was before this tick's move: above the top means it came down onto the tile, below means it
        // flew into its side, and then it goes back there so it sticks out of the face.
        var vel = arrow.getComponent(VelocityComponent.class).map(v -> v.v).orElse(Vector3.Zero);
        boolean landed = at.pos.z - vel.z * delta > top;
        if (!landed && p.bounces > 0) {
            bounce(p, at.pos, vel, delta);
            impact(p, at);
            return true;
        }
        if (landed) at.pos.z = top;
        else at.pos.mulAdd(vel, -delta);
        impact(p, at);
        // A sealed tile may be invisible, so an arrow stuck in it would hang in the air.
        if (!p.type.sticks() || sealed) {
            world.despawn(arrow);
            return true;
        }
        // Keep the pitch of the last frame in the air, so it stays nose-down in the ground.
        arrow.removeComponent(VelocityComponent.class).removeComponent(GravityComponent.class);
        p.stuck = 0;
        return true;
    }

    /**
     * Hits the targets the flying {@code arrow} overlaps, in turn, until it runs out of pierce and despawns.
     */
    private void strike(World world, Entity arrow, ProjectileComponent p, TransformComponent at) {
        // Each target joins `struck`, so the loop ends.
        while (true) {
            var target = Hits.first(world, hits, p.shooter, (e, t) -> !p.struck.contains(e)
                && Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) <= HIT_RADIUS
                && at.pos.z <= t.pos.z + HIT_HEIGHT);
            if (target.isEmpty()) return;
            p.struck.add(target.get());
            impact(p, at);
            var hit = p.hit != null ? Optional.of(p.hit) : Combat.attack(p.shooter, rng);
            hit.ifPresent(h -> {
                hits.land(p.shooter, target.get(), h, p.dir, p.knockback);
                if (p.type.splash() > 0) splash(world, p, at, h);
            });
            if (--p.pierce < 0) {
                world.despawn(arrow);
                return;
            }
        }
    }

    /**
     * Records an impact where the projectile is now, for clients to show.
     */
    private void impact(ProjectileComponent p, TransformComponent at) {
        impacts.add(new ImpactComponent(p.type.style(), new Vector3(at.pos), new Vector2(p.dir)));
    }

    /**
     * Takes a projectile that flew into a wall back to where it was before this tick's move, and mirrors its flight on
     * the axis that took it in: both at a corner.
     */
    private void bounce(ProjectileComponent p, Vector3 pos, Vector3 vel, float delta) {
        float f = pos.x - vel.x * delta, g = pos.y - vel.y * delta;
        boolean alongF = blocked(pos.x, g, pos.z), alongG = blocked(f, pos.y, pos.z);
        // Neither alone: it clipped a corner diagonally.
        if (alongF || !alongG) {
            vel.x = -vel.x;
            p.dir.x = -p.dir.x;
        }
        if (alongG || !alongF) {
            vel.y = -vel.y;
            p.dir.y = -p.dir.y;
        }
        pos.x = f;
        pos.y = g;
        p.bounces--;
        p.flown = 0;
    }

    private boolean blocked(float f, float g, float h) {
        return level.sealedAt(f, g) || !Float.isNaN(level.blockTopAt(f, g, h));
    }

    /**
     * Lands {@code hit} on every target within the projectile's splash radius of where it is now, pushed away from
     * there. The target hit directly is already invulnerable, and the shooter's allies are never hit, so both are skipped.
     */
    private void splash(World world, ProjectileComponent p, TransformComponent at, Hit hit) {
        Hits.eachTarget(world, hits, p.shooter, (target, t) -> {
            if (Vector2.dst(at.pos.x, at.pos.y, t.pos.x, t.pos.y) > p.type.splash()) return;
            // Its body spans its feet to HIT_HEIGHT above them; it must come within the radius of the impact height.
            if (t.pos.z > at.pos.z + p.type.splash() || at.pos.z > t.pos.z + HIT_HEIGHT + p.type.splash()) return;
            var away = new Vector2(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
            if (away.isZero(0.01f)) away.set(p.dir);
            hits.land(p.shooter, target, hit, away.nor(), p.knockback);
        });
    }
}
