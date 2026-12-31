package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Sets the horizontal velocity of {@link ChaseAIComponent} entities. Each chases the nearest living foe, of another
 * {@link io.github.asdru22.fridium.components.combat.TeamComponent team}. Within range
 * of it they walk straight at it
 * when nothing is in the way, and follow an A* path over the {@link NavGrid} otherwise. They stop near it only where their
 * strike gets to it, so one behind a wall walks around. A pet
 * ({@link FollowOwnerComponent}) with no foe to chase walks after its owner the same way, stopping
 * {@link #FOLLOW_DISTANCE} tiles short. A mob that was hit ({@link AggroComponent}) chases whoever hit it instead, at
 * any distance. A roaming mob ({@link RoamComponent}) with nobody to chase walks to the point
 * {@link RoamSystem} picked, at {@link #ROAM_PACE} of its speed, or home at full speed. Every chaser is also pushed
 * away from chasers closer than {@link #SEPARATION_RADIUS}, so a pack spreads out around the player instead of
 * stacking on one spot; on its way around something it heeds only those ahead of it, so that a pack goes through a
 * narrow gap one after the other. Knocked-back and dying chasers stand still, and so does one {@link CommittedComponent committed}
 * to something, unless that moves it.
 */
public final class ChaseSystem implements GameSystem {
    /**
     * Chasers closer than this, in tiles, push each other apart.
     */
    private static final float SEPARATION_RADIUS = 1.1f;
    /**
     * Strength of the push at zero distance, relative to the pull toward the player.
     */
    private static final float SEPARATION_WEIGHT = 1.6f;
    /**
     * How far before {@code stopDistance} a chaser starts slowing down, in tiles.
     */
    private static final float ARRIVAL_BAND = 0.5f;
    /**
     * Steering weaker than this, as a fraction of full speed, is dropped, so crowded chasers stand still.
     */
    private static final float DEAD_ZONE = 0.15f;
    /**
     * Seconds between path recomputations while the player stays on one tile.
     */
    private static final float REPATH_INTERVAL = 0.5f;
    /**
     * A waypoint closer than this, in tiles, counts as reached.
     */
    private static final float WAYPOINT_REACHED = 0.2f;
    /**
     * Tiles from its owner where a pet with nothing to chase stops.
     */
    private static final float FOLLOW_DISTANCE = 1.2f;
    /**
     * Fraction of its speed a mob wanders at; it walks home at full speed.
     */
    private static final float ROAM_PACE = 0.5f;

    private final NavGrids grids;
    /**
     * Tells whether a wall is in the way of a chaser's strike; null on open ground, where none ever is.
     */
    private final HitResolver hits;
    /**
     * Positions of the chasers this frame, for separation; reused between frames.
     */
    private final List<Vector3> chasers = new ArrayList<>();
    /**
     * The living entities with a team this frame.
     */
    private final Targeting targets = new Targeting();
    private final Vector2 steer = new Vector2();
    private final Vector2 push = new Vector2();
    /**
     * The tile the one it goes for is on.
     */
    private final GridPoint2 goal = new GridPoint2();
    /**
     * The foe the chaser being steered goes for, or null if none is alive.
     */
    private Vector3 target;
    /**
     * Where one as large as the chaser being updated fits.
     */
    private NavGrid grid;
    /**
     * Highest step, in blocks, the chaser being updated gets up: see {@link Movers#climb}.
     */
    private float climb;
    /**
     * Where on its path the chaser being steered goes now, or null if it follows none.
     */
    private Vector2 waypoint;

    /**
     * Chasers whose strikes no wall stops.
     */
    public ChaseSystem(NavGrids grids) {
        this(grids, null);
    }

    public ChaseSystem(NavGrids grids, HitResolver hits) {
        this.grids = grids;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        targets.refresh(world);

        chasers.clear();
        world.eachEntity(ChaseAIComponent.class, TransformComponent.class, (e, ai, t) -> {
            if (!e.hasComponent(DyingComponent.class)) chasers.add(t.pos);
        });

        world.eachEntity(ChaseAIComponent.class, TransformComponent.class, (e, ai, t) -> e.getComponent(VelocityComponent.class).ifPresent(vel -> {
            vel.v.x = 0;
            vel.v.y = 0;
            if (e.hasComponent(DyingComponent.class) || e.hasComponent(CommittedComponent.class)) return;
            if (e.getComponent(KnockbackComponent.class).map(KnockbackComponent::active).orElse(false)) return;

            steer.setZero();
            waypoint = null;
            grid = grids.of(HitboxComponent.of(e));
            climb = Movers.climb(e);
            var roam = e.getComponent(RoamComponent.class).orElse(null);
            var aggro = e.getComponent(AggroComponent.class).orElse(null);
            boolean taunted = aggro != null && aggro.taunted;
            // A hit draws only the walk; a taunt draws the blows too, so it is left to Targeting#foe, as in StrikeSystem.
            var angry = aggro == null || taunted || aggro.target == null ? null
                : aggro.target.getComponent(TransformComponent.class).orElse(null);
            Entity quarry;
            if (angry != null) {
                // Whoever hit it last, however far they are: no range check.
                target = angry.pos;
                quarry = aggro.target;
                ai.chasing = true;
            } else {
                // A mob walking back home ignores foes until it gets there.
                var foe = roam != null && roam.returning && !taunted ? null : targets.foe(e, t.pos);
                target = foe == null ? null : foe.pos();
                quarry = foe == null ? null : foe.entity();
                if (taunted) ai.chasing = target != null;
                else updateChasing(ai, foe == null ? Float.POSITIVE_INFINITY
                    : foe.gap(HitboxComponent.middle(e, t.pos)).length());
            }
            if (ai.chasing) {
                seek(ai, t.pos, ai.stopDistance, () -> strikes(e, t.pos, quarry), delta);
            } else if (roam != null && roam.walking) {
                target = roam.destination;
                seek(ai, t.pos, 0, () -> true, delta);
                if (!roam.returning) steer.scl(ROAM_PACE);
            } else {
                e.getComponent(FollowOwnerComponent.class).ifPresent(follow -> {
                    if (!world.contains(follow.owner()) || !Combat.alive(follow.owner())) return;
                    follow.owner().getComponent(TransformComponent.class).ifPresent(owner -> {
                        target = owner.pos;
                        seek(ai, t.pos, FOLLOW_DISTANCE, () -> true, delta);
                    });
                });
            }
            separate(t.pos);
            steer.add(push.scl(SEPARATION_WEIGHT));

            float strength = steer.len();
            if (strength < DEAD_ZONE) return;
            if (strength > 1) steer.scl(1 / strength);
            float speed = speed(e, ai) * Pace.of(e);
            vel.v.x = steer.x * speed;
            vel.v.y = steer.y * speed;
        }));
    }

    /**
     * Tiles per second it walks at: its {@link Stat#MOVE_SPEED}, which effects change, or its chase's speed for one
     * without that stat, such as a pet.
     */
    private static float speed(Entity e, ChaseAIComponent ai) {
        float stat = Combat.stat(e, Stat.MOVE_SPEED);
        return stat > 0 ? stat : ai.speed;
    }

    /**
     * Whether it goes on, or starts, chasing a foe whose body is {@code away} tiles from its middle; infinite for none.
     */
    private static void updateChasing(ChaseAIComponent ai, float away) {
        boolean was = ai.chasing;
        ai.chasing = away <= (was ? ai.loseRange : ai.aggroRange);
        if (was && !ai.chasing) ai.clearPath();
    }

    /**
     * Whether nothing is in the way of a strike of {@code e}, standing at {@code pos}, at {@code foe}, which is the
     * {@link #target}. True for one that does not strike.
     */
    private boolean strikes(Entity e, Vector3 pos, Entity foe) {
        return hits == null || e.getComponent(StrikeComponent.class)
            .map(strike -> strike.blow.open(hits, e, pos, foe, target)).orElse(true);
    }

    /**
     * Sets {@link #steer} to the pull toward {@link #target}, scaled down as the chaser gets within {@code stopDistance}
     * tiles of it; as long as it is not {@code there}, which is asked only then, it goes on as near as it gets.
     */
    private void seek(ChaseAIComponent ai, Vector3 pos, float stopDistance, BooleanSupplier there, float delta) {
        float dist = Vector2.dst(pos.x, pos.y, target.x, target.y);
        float arrival = Math.clamp((dist - stopDistance) / ARRIVAL_BAND, 0f, 1f);
        if (arrival < 1 && !there.getAsBoolean()) arrival = Math.min(1, dist / ARRIVAL_BAND);
        if (arrival == 0) return;

        if (grid.lineOfSight(pos, target.x, target.y, climb)) {
            ai.clearPath();
            steer.set(target.x - pos.x, target.y - pos.y);
        } else if (!followPath(ai, pos, delta)) {
            // No path, for instance when the player stands off the floor: head straight for them.
            steer.set(target.x - pos.x, target.y - pos.y);
        }
        steer.nor().scl(arrival);
    }

    /**
     * Points {@link #steer} at the next waypoint of the path, recomputing it when stale. False if there is none.
     */
    private boolean followPath(ChaseAIComponent ai, Vector3 pos, float delta) {
        goal.set(NavGrid.tile(target.x), NavGrid.tile(target.y));
        ai.repathTimer -= delta;
        // Not at once when there was no path: looking for one that does not exist goes over every tile in reach.
        if (ai.repathTimer <= 0 || !goal.equals(ai.pathGoal)) {
            grid.findPath(pos, target, climb, ai.path);
            ai.next = 0;
            ai.pathGoal.set(goal);
            ai.repathTimer = REPATH_INTERVAL;
        }
        if (ai.path.isEmpty()) return false;

        // Skip waypoints already reached, and any the chaser can walk to directly, so it does not zigzag point by point.
        while (ai.next < ai.path.size - 1) {
            var after = ai.path.get(ai.next + 1);
            var current = ai.path.get(ai.next);
            boolean reached = Vector2.dst(pos.x, pos.y, current.x, current.y) < WAYPOINT_REACHED;
            if (!reached && !grid.lineOfSight(pos, after.x, after.y, climb)) break;
            ai.next++;
        }
        waypoint = ai.path.get(ai.next);
        steer.set(waypoint.x - pos.x, waypoint.y - pos.y);
        return !steer.isZero();
    }

    /**
     * Sets {@link #push} to the sum of pushes away from nearby chasers, stronger the closer they are. One that is farther
     * from the {@link #waypoint} gives way instead of pushing back: two side by side before a gap would else hold each other
     * off it for good.
     */
    private void separate(Vector3 pos) {
        push.setZero();
        for (var other : chasers) {
            if (other == pos) continue;
            float dx = pos.x - other.x;
            float dy = pos.y - other.y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d >= SEPARATION_RADIUS || givesWay(other, pos)) continue;
            float weight = 1 - d / SEPARATION_RADIUS;
            if (d < 1e-4f) {
                // Exactly on top of each other: split along an arbitrary but stable axis.
                push.add(System.identityHashCode(pos) < System.identityHashCode(other) ? weight : -weight, 0);
                continue;
            }
            push.add(dx / d * weight, dy / d * weight);
        }
    }

    /**
     * Whether the chaser at {@code other} lets the one at {@code pos} go first to its {@link #waypoint}.
     */
    private boolean givesWay(Vector3 other, Vector3 pos) {
        if (waypoint == null) return false;
        float theirs = Vector2.dst2(other.x, other.y, waypoint.x, waypoint.y);
        float own = Vector2.dst2(pos.x, pos.y, waypoint.x, waypoint.y);
        // As near as each other: one of them, always the same.
        return theirs == own ? System.identityHashCode(other) > System.identityHashCode(pos) : theirs > own;
    }
}
