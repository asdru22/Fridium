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
 * passed on its way since the last tick, nearest first, other than its shooter and the shooter's allies, which it flies through, through {@link HitResolver#land}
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
    /**
     * Tiles between the points at which the way into a block is looked at, to tell where it was entered.
     */
    private static final float ENTRY_STEP = 0.05f;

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
            // Targets on its way first, even in the tick it reaches a block: they stand in front of it.
            if (strike(world, p, way(arrow, at, delta))) {
                world.despawn(arrow);
                return;
            }
            reachBlock(world, arrow, p, at, delta);
            if (p.type.range() > 0 && p.flown >= p.type.range()) world.despawn(arrow);
        });
        // Spawned after the loop: spawning adds to the entity list being iterated.
        for (var impact : impacts) world.spawn().addComponent(ImpactComponent.class, impact);
        impacts.clear();
    }

    /**
     * What the flying {@code arrow} flew since the last tick, up to the block it is in now, if any.
     */
    private Way way(Entity arrow, TransformComponent at, float delta) {
        var to = new Vector3(at.pos);
        var from = arrow.getComponent(VelocityComponent.class).map(v -> new Vector3(at.pos).mulAdd(v.v, -delta))
            .orElseGet(() -> new Vector3(at.pos));
        if (!blocked(to.x, to.y, to.z)) return new Way(from, to);
        int steps = Math.max(1, (int) Math.ceil(from.dst(to) / ENTRY_STEP));
        var free = new Vector3(from);
        var next = new Vector3();
        for (int i = 1; i < steps; i++) {
            next.set(from).lerp(to, (float) i / steps);
            if (blocked(next.x, next.y, next.z)) break;
            free.set(next);
        }
        return new Way(from, free);
    }

    /**
     * If the flying {@code arrow} is inside a block, it lands on its top, bounces off its side or sticks in it (or
     * despawns where it cannot stick).
     */
    private void reachBlock(World world, Entity arrow, ProjectileComponent p, TransformComponent at, float delta) {
        // Arrows fly over walls lower than them, unlike actors, which no wall lets through. A sealed tile, such
        // as a barrier, reaches up forever, so they always fly into its side.
        boolean sealed = level.sealedAt(at.pos.x, at.pos.y);
        // Under a floating block it flies on, until it hits the block or the floor.
        float top = sealed ? Float.POSITIVE_INFINITY : level.blockTopAt(at.pos.x, at.pos.y, at.pos.z);
        if (Float.isNaN(top)) return;
        // Where it was before this tick's move: above the top means it came down onto the tile, below means it
        // flew into its side, and then it goes back there so it sticks out of the face.
        var vel = arrow.getComponent(VelocityComponent.class).map(v -> v.v).orElse(Vector3.Zero);
        boolean landed = at.pos.z - vel.z * delta > top;
        if (!landed && p.bounces > 0) {
            bounce(p, at.pos, vel, delta);
            impact(p, at.pos);
            return;
        }
        if (landed) at.pos.z = top;
        else at.pos.mulAdd(vel, -delta);
        impact(p, at.pos);
        // A sealed tile may be invisible, so an arrow stuck in it would hang in the air.
        if (!p.type.sticks() || sealed) {
            world.despawn(arrow);
            return;
        }
        // Keep the pitch of the last frame in the air, so it stays nose-down in the ground.
        arrow.removeComponent(VelocityComponent.class).removeComponent(GravityComponent.class);
        p.stuck = 0;
    }

    /**
     * Hits the targets on {@code way}, in the order the projectile passed them, until it runs out of pierce. Whether it
     * did.
     */
    private boolean strike(World world, ProjectileComponent p, Way way) {
        // Each target joins `struck`, so the loop ends.
        while (true) {
            var passed = firstPassed(world, p, way);
            if (passed == null) return false;
            p.struck.add(passed.target);
            impact(p, passed.at);
            var hit = p.hit != null ? Optional.of(p.hit) : Combat.attack(p.shooter, rng);
            hit.ifPresent(h -> {
                hits.land(p.shooter, p.source, passed.target, h, p.dir, p.knockback);
                if (p.type.splash() > 0) splash(world, p, passed.at, h);
            });
            if (--p.pierce < 0) return true;
        }
    }

    /**
     * The first target on {@code way} not struck yet, or null.
     */
    private Passed firstPassed(World world, ProjectileComponent p, Way way) {
        var first = new Passed[1];
        Hits.eachTarget(world, hits, p.shooter, p.source, (target, t) -> {
            if (p.struck.contains(target)) return;
            float share = way.nearest(t.pos);
            var at = new Vector3(way.from).lerp(way.to, share);
            if (Vector2.dst(at.x, at.y, t.pos.x, t.pos.y) > HIT_RADIUS || at.z > t.pos.z + HIT_HEIGHT) return;
            if (first[0] == null || share < first[0].share) first[0] = new Passed(target, share, at);
        });
        return first[0];
    }

    /**
     * Records an impact at {@code at}, for clients to show.
     */
    private void impact(ProjectileComponent p, Vector3 at) {
        impacts.add(new ImpactComponent(p.type.style(), new Vector3(at), new Vector2(p.dir)));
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
     * Lands {@code hit} on every target within the projectile's splash radius of {@code at}, pushed away from
     * there. The target hit directly is already invulnerable, and the shooter's allies are never hit, so both are skipped.
     */
    private void splash(World world, ProjectileComponent p, Vector3 at, Hit hit) {
        Hits.eachTarget(world, hits, p.shooter, p.source, (target, t) -> {
            if (Vector2.dst(at.x, at.y, t.pos.x, t.pos.y) > p.type.splash()) return;
            // Its body spans its feet to HIT_HEIGHT above them; it must come within the radius of the impact height.
            if (t.pos.z > at.z + p.type.splash() || at.z > t.pos.z + HIT_HEIGHT + p.type.splash()) return;
            var away = new Vector2(t.pos.x - at.x, t.pos.y - at.y);
            if (away.isZero(0.01f)) away.set(p.dir);
            hits.land(p.shooter, p.source, target, hit, away.nor(), p.knockback);
        });
    }

    /**
     * The straight line a projectile flew in one tick.
     */
    private record Way(Vector3 from, Vector3 to) {
        /**
         * How far along, from 0 to 1, it comes closest to {@code pos} on the floor.
         */
        float nearest(Vector3 pos) {
            float df = to.x - from.x, dg = to.y - from.y, length2 = df * df + dg * dg;
            if (length2 == 0) return 1;
            return Math.clamp(((pos.x - from.x) * df + (pos.y - from.y) * dg) / length2, 0f, 1f);
        }
    }

    /**
     * A target a projectile passed: how far along its {@link Way}, and where the projectile was then.
     */
    private record Passed(Entity target, float share, Vector3 at) {
    }
}
