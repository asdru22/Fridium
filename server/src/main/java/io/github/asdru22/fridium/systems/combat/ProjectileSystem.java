package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ImpactComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StruckComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

/**
 * Lands {@link ProjectileComponent}s. {@link PhysicsSystem} moves them by their {@link VelocityComponent} and {@link GravityComponent}; here a
 * flying projectile hits each living, vulnerable entity with {@link HealthComponent} it
 * passed on its way since the last tick, nearest first, other than its shooter and the shooter's allies, which it flies through, through {@link HitResolver#land}
 * with its fixed hit or that of the attack it was shot with ({@link io.github.asdru22.fridium.combat.WeaponAttack}) and a crit
 * roll. Its shooter's own things that wait to be struck ({@link StruckComponent}) count as targets too, unless it is for
 * {@link ProjectileComponent#foesOnly foes only}, but take no hit. It flies on through {@link ProjectileComponent#pierce} targets and despawns on the next, unless it has
 * {@link ProjectileComponent#jumps} left and a foe it has not struck stands near with nothing in between: then it turns
 * and flies straight at that one, whether the last one took the hit, dodged or blocked it; each target it hits
 * also lands the same hit on others within {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#splash} tiles, pushed away from the impact. A
 * projectile that reaches the ground, or flies into a wall or the side of a raised tile, sticks there for
 * {@link ProjectileComponent#stays} seconds without splashing, then despawns; one that does not {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#sticks}
 * despawns there at once. One with {@link ProjectileComponent#bounces} left bounces off a wall or side instead,
 * one without gravity despawns if it leaves the level, and one with a
 * {@link io.github.asdru22.fridium.content.projectiles.ProjectileDef#range} once it flew that far. Each target struck and each ground or wall reached spawns an {@link ImpactComponent}, so clients
 * can show it, and where it stops for good its {@link ProjectileComponent#ends} are told. Add it after
 * {@link PhysicsSystem}.
 */
public final class ProjectileSystem implements GameSystem {
    /**
     * How wide a target counts as, in tiles, plus the arrow's own width.
     */
    private static final float HIT_RADIUS = 0.35f;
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
    /**
     * Those to tell where a projectile stopped this tick, once iteration ends.
     */
    private final List<Consumer<World>> stops = new ArrayList<>();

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
                if (p.stuck >= p.stays) world.despawn(arrow);
                return;
            }
            // As long as PhysicsSystem let it fly, slowed or not.
            float passed = Pace.delta(arrow, delta);
            // Without gravity it may fly level or upward, so past the edge of the level nothing would ever stop it.
            if (p.type.gravity() == 0 && !level.inside(Ground.tile(at.pos.x), Ground.tile(at.pos.y))) {
                stop(p, at.pos);
                world.despawn(arrow);
                return;
            }
            p.flown += arrow.getComponent(VelocityComponent.class).map(v -> Vector2.len(v.v.x, v.v.y)).orElse(0f) * passed;
            // Targets on its way first, even in the tick it reaches a block: they stand in front of it.
            var way = way(arrow, p, at.pos, passed);
            if (strike(world, arrow, p, at, way)) {
                stop(p, at.pos);
                world.despawn(arrow);
                return;
            }
            steer(arrow, p, at);
            if (p.type.ghostly()) strikePassed(world, p, way);
            else {
                var into = new Vector3(at.pos);
                // Struck last: one that breaks then lets fall what just stuck in it.
                if (reachBlock(world, arrow, p, at, way)) strikeBlock(world, p, into);
            }
            if (p.type.range() > 0 && p.flown >= p.type.range()) {
                stop(p, at.pos);
                world.despawn(arrow);
            }
        });
        // Spawned after the loop: spawning adds to the entity list being iterated.
        for (var impact : impacts) world.spawn().addComponent(ImpactComponent.class, impact);
        impacts.clear();
        for (var stop : stops) stop.accept(world);
        stops.clear();
    }

    /**
     * {@code p} stops {@code at} for good: has those it carries told so, this once.
     */
    private void stop(ProjectileComponent p, Vector3 at) {
        var where = new Vector3(at);
        for (var end : p.ends) stops.add(world -> end.ended(world, where));
        p.ends.clear();
    }

    /**
     * What the flying {@code arrow} flew since the last tick, up to the first block that stops it, if any: then
     * {@code pos} is put just inside of that, as a fast one may be past a trunk by now. The corner of a block as wide as
     * its tile does not stop one that is past it by the end of the tick, so shots down from a ledge clear its edge.
     */
    private Way way(Entity arrow, ProjectileComponent p, Vector3 pos, float delta) {
        var from = arrow.getComponent(VelocityComponent.class).map(v -> new Vector3(pos).mulAdd(v.v, -delta))
            .orElseGet(() -> new Vector3(pos));
        var free = new Vector3(from);
        if (p.type.ghostly()) return new Way(from, new Vector3(pos));
        int steps = Math.max(1, (int) Math.ceil(from.dst(pos) / ENTRY_STEP));
        var next = new Vector3();
        boolean ends = blocked(pos.x, pos.y, pos.z);
        for (int i = 1; i <= steps; i++) {
            next.set(from).lerp(pos, (float) i / steps);
            if (blocked(next.x, next.y, next.z)
                && (ends || Float.isNaN(level.blockTop(Ground.tile(next.x), Ground.tile(next.y), next.z)))) {
                pos.set(next);
                break;
            }
            free.set(next);
        }
        return new Way(from, free);
    }

    /**
     * If the flying {@code arrow} is inside a block, it lands on its top, bounces off its side or sticks in it (or
     * despawns where it cannot stick). Returns whether it was.
     *
     * @param way what it flew this tick
     */
    private boolean reachBlock(World world, Entity arrow, ProjectileComponent p, TransformComponent at, Way way) {
        // Under a floating block it flies on, until it hits the block or the floor. A barrier has no top, so it always
        // flies into the side of what is under one.
        float top = level.blockTopAt(at.pos.x, at.pos.y, at.pos.z);
        if (Float.isNaN(top)) return false;
        // A barrier is invisible, so an arrow stuck in it would hang in the air.
        boolean unseen = level.barredAt(at.pos.x, at.pos.y, at.pos.z);
        // Where it was before this tick's move: above the top means it came down onto the tile, below means it
        // flew into its side, and then it goes back there so it sticks out of the face.
        var vel = arrow.getComponent(VelocityComponent.class).map(v -> v.v).orElse(Vector3.Zero);
        boolean landed = way.from.z > top;
        if (!landed && p.bounces > 0) {
            bounce(p, at.pos, vel, way);
            impact(p, at.pos);
            return true;
        }
        if (landed) at.pos.z = top;
        else at.pos.set(way.from);
        impact(p, at.pos);
        stop(p, at.pos);
        if (!p.type.sticks() || unseen) {
            world.despawn(arrow);
            return true;
        }
        // Keep the pitch of the last frame in the air, so it stays nose-down in the ground.
        arrow.removeComponent(VelocityComponent.class).removeComponent(GravityComponent.class);
        p.stuck = 0;
        return true;
    }

    /**
     * {@code p} flew into the block that the point {@code into} is in.
     */
    private void strikeBlock(World world, ProjectileComponent p, Vector3 into) {
        if (p.harmless) return;
        hits.strikeBlocks(world, p.shooter, (feet, wide) -> Math.abs(into.x - feet.x) <= wide
            && Math.abs(into.y - feet.y) <= wide && into.z > feet.z && into.z <= feet.z + 1);
    }

    /**
     * {@code p}, which nothing stops, flew through the blocks on {@code way}.
     */
    private void strikePassed(World world, ProjectileComponent p, Way way) {
        if (p.harmless) return;
        hits.strikeBlocks(world, p.shooter, (feet, wide) -> {
            var at = new Vector3(way.from).lerp(way.to, way.nearest(feet));
            return Vector2.dst(at.x, at.y, feet.x, feet.y) <= HIT_RADIUS + wide
                && at.z >= feet.z && at.z <= feet.z + HIT_HEIGHT;
        });
    }

    /**
     * Hits the targets on {@code way}, in the order the projectile passed them, until it runs out of pierce. Whether it
     * did, and does not jump on.
     */
    private boolean strike(World world, Entity arrow, ProjectileComponent p, TransformComponent at, Way way) {
        if (p.harmless) return false;
        // Each target joins `struck`, so the loop ends.
        while (true) {
            var passed = firstPassed(world, p, way);
            if (passed == null) return false;
            p.struck.add(passed.target);
            impact(p, passed.at);
            var hit = hit(p);
            var thing = passed.target.getComponent(StruckComponent.class);
            thing.ifPresent(t -> t.struck = true);
            hit.ifPresent(h -> {
                if (thing.isEmpty()) land(world, p, passed.target, h, p.dir);
                if (p.type.splash() > 0) splash(world, p, passed.at, h);
            });
            if (--p.pierce >= 0) continue;
            boolean jumps = jump(world, arrow, p, passed.target, passed.at);
            // Where it turns, or stops.
            at.pos.set(passed.at);
            return !jumps;
        }
    }

    /**
     * Lands {@code hit} of {@code p}, as those it carries change it, on {@code target}, and has those it carries told if it took it.
     */
    private void land(World world, ProjectileComponent p, Entity target, Hit hit, Vector2 away) {
        for (var strike : p.strikes) hit = strike.striking(world, target, hit);
        if (hits.land(p.shooter, p.source, target, hit, away, p.knockback) != Hit.Result.LANDED) return;
        for (var strike : p.strikes) strike.struck(target);
    }

    /**
     * What {@code p} deals to one target, with a crit roll of its own unless its hit is fixed, times its {@link ProjectileComponent#power}.
     */
    private Optional<Hit> hit(ProjectileComponent p) {
        var hit = p.hit != null ? Optional.of(p.hit)
            : p.attack == null ? Combat.attack(p.shooter, rng) : Optional.of(p.attack.roll(rng, false));
        return hit.map(h -> h.scaled(p.power));
    }

    /**
     * Turns {@code arrow}, which just hit someone at {@code from}, to the nearest foe it has not struck yet, if it has a
     * jump left and there is one within {@link ProjectileDef#JUMP_REACH} with no block in between. Whether it did.
     */
    private boolean jump(World world, Entity arrow, ProjectileComponent p, Entity struck, Vector3 from) {
        if (p.jumps <= 0) return false;
        var center = struck.getComponent(TransformComponent.class).map(t -> t.pos).orElse(from);
        var nearest = new Entity[1];
        float[] closest = {ProjectileDef.JUMP_REACH};
        Hits.eachTarget(world, hits, p.shooter, p.source, (target, t) -> {
            float distance = Vector2.dst(center.x, center.y, t.pos.x, t.pos.y);
            if (distance > closest[0] || p.struck.contains(target)
                || !free(from, Launch.straightAt(from, t.pos, 1), from.dst(t.pos)))
                return;
            closest[0] = distance;
            nearest[0] = target;
        });
        if (nearest[0] == null) return false;
        p.jumps--;
        p.pierce = 0;
        p.goal = nearest[0];
        // It flies straight at its goal, not in an arc.
        arrow.removeComponent(GravityComponent.class);
        var velocity = arrow.getComponent(VelocityComponent.class).orElseThrow().v;
        head(p, velocity, from, velocity.len());
        return true;
    }

    /**
     * Whether nothing blocks the line of {@code length} tiles from {@code from} along the unit vector {@code dir}.
     */
    private boolean free(Vector3 from, Vector3 dir, float length) {
        var point = new Vector3();
        for (float d = 0; d < length; d += ENTRY_STEP) {
            point.set(from).mulAdd(dir, d);
            if (blocked(point.x, point.y, point.z)) return false;
        }
        return true;
    }

    /**
     * Keeps a jumping projectile pointed at its goal, wherever that walks. Once the goal is dead or passed without being
     * hit, such as for its invulnerability frames, the projectile falls as it did before it jumped.
     */
    private void steer(Entity arrow, ProjectileComponent p, TransformComponent at) {
        if (p.goal == null) return;
        var velocity = arrow.getComponent(VelocityComponent.class).map(v -> v.v).orElse(null);
        var goal = p.goal.getComponent(TransformComponent.class).filter(t -> Combat.alive(p.goal)).map(t -> t.pos).orElse(null);
        boolean ahead = goal != null && velocity != null
            && (goal.x - at.pos.x) * velocity.x + (goal.y - at.pos.y) * velocity.y > 0;
        if (ahead) {
            head(p, velocity, at.pos, velocity.len());
            return;
        }
        p.goal = null;
        if (p.type.gravity() != 0) arrow.addComponent(GravityComponent.class, new GravityComponent(p.type.gravity()));
    }

    /**
     * Points {@code velocity} from {@code from} at the projectile's goal, at {@code speed}, and what it pushes along.
     */
    private static void head(ProjectileComponent p, Vector3 velocity, Vector3 from, float speed) {
        p.goal.getComponent(TransformComponent.class)
            .ifPresent(t -> velocity.set(Launch.straightAt(from, t.pos, speed)));
        if (velocity.x != 0 || velocity.y != 0) p.dir.set(velocity.x, velocity.y).nor();
    }

    /**
     * The first target on {@code way} not struck yet, or null.
     */
    private Passed firstPassed(World world, ProjectileComponent p, Way way) {
        var first = new Passed[1];
        BiConsumer<Entity, TransformComponent> look = (target, t) -> {
            if (p.struck.contains(target)) return;
            float share = way.nearest(t.pos);
            var at = new Vector3(way.from).lerp(way.to, share);
            if (Vector2.dst(at.x, at.y, t.pos.x, t.pos.y) > HIT_RADIUS || at.z > t.pos.z + HIT_HEIGHT) return;
            if (first[0] == null || share < first[0].share) first[0] = new Passed(target, share, at);
        };
        Hits.eachTarget(world, hits, p.shooter, p.source, look);
        if (!p.foesOnly) world.eachEntity(StruckComponent.class, TransformComponent.class, (e, thing, t) -> {
            if (thing.by(p.shooter)) look.accept(e, t);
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
    private void bounce(ProjectileComponent p, Vector3 pos, Vector3 vel, Way way) {
        // Asked from right before the wall: from farther off, one axis alone would miss a trunk.
        boolean alongF = blocked(pos.x, way.to.y, pos.z), alongG = blocked(way.to.x, pos.y, pos.z);
        // Neither alone: it clipped a corner diagonally.
        if (alongF || !alongG) {
            vel.x = -vel.x;
            p.dir.x = -p.dir.x;
        }
        if (alongG || !alongF) {
            vel.y = -vel.y;
            p.dir.y = -p.dir.y;
        }
        pos.x = way.from.x;
        pos.y = way.from.y;
        p.bounces--;
        p.flown = 0;
    }

    private boolean blocked(float f, float g, float h) {
        return !Float.isNaN(level.blockTopAt(f, g, h));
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
            land(world, p, target, hit, away.nor());
        });
        hits.strikeBlocks(world, p.shooter, StruckArea.around(at, p.type.splash()));
    }

    /**
     * The straight line a projectile flew in one tick, up to where it was still free.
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
