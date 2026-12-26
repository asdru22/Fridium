package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.RushEnd;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Movement;
import io.github.asdru22.fridium.physics.RushPath;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Server side: runs {@link RushComponent}s. A mob chasing a hero within its {@link Rush}'s range turns to it and winds up,
 * standing still, its line and where it ends fixed then and there; when the wind-up is over it runs along the line,
 * hitting each foe in the way once, until its length or something in the way stops it. Whatever its target does
 * meanwhile, it neither turns nor picks another: it is {@link CommittedComponent committed}, so chasing, roaming and
 * strikes leave it alone, and nothing pushes it, or the line would be wrong. Only an interruption
 * ({@link RushComponent#interrupt}) or its death ends it early.
 * <p>
 * Add it after everything that sets a mob's velocity, {@link io.github.asdru22.fridium.systems.physics.HopSystem}
 * included, as it climbs ledges on its own ({@link RushPath}), and before
 * {@link io.github.asdru22.fridium.systems.physics.PhysicsSystem}, which moves the mob.
 */
public final class RushSystem implements GameSystem {
    /**
     * Seconds the server winds up for longer than {@link Rush#warning}: clients of a friend's game draw mobs this far
     * behind the newest snapshot, which may itself be one late, while heroes are hit where the server has them now.
     */
    public static final float DRAWN_LATE = (Network.REMOTE_DELAY + Network.SNAPSHOT_EVERY) * Network.TICK;
    /**
     * Tiles short of its target a way may end and still count as clear, for one with its back to a wall.
     */
    private static final float SHORT = 0.15f;
    /**
     * Tiles it must get along its line at least, or it does not start: with less there is no line to see.
     */
    private static final float SHORTEST = 0.5f;
    /**
     * How far above or below the rusher, in tiles, it still hits someone: higher than a jump, so it takes a step aside.
     */
    private static final float HIT_HEIGHT = 1.5f;
    /**
     * Degrees off the line it pushes whom it hits, to the side they stand on: far enough to throw them out of the way,
     * and close enough to the line that a guard raised toward the rusher still blocks.
     */
    private static final float ASIDE = 30;

    private final RandomGenerator rng;
    private final Level level;
    private final HitResolver hits;
    private final Targeting targets = new Targeting();
    /**
     * This tick's steps and stops, dealt with after iterating: a stop may spawn entities.
     */
    private final List<Step> steps = new ArrayList<>();
    private final List<Stopped> stops = new ArrayList<>();

    public RushSystem(RandomGenerator rng, Level level, HitResolver hits) {
        this.rng = rng;
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        if (world.first(RushComponent.class).isEmpty()) return;
        targets.refresh(world);
        world.eachEntity(RushComponent.class, TransformComponent.class, (mob, rush, t) ->
            mob.getComponent(VelocityComponent.class).ifPresent(v -> advance(mob, rush, t.pos, v.v, delta)));
        for (var step : steps) strike(world, step);
        for (var stop : stops) stop.end.ended(stop.at(world, level, hits));
        steps.clear();
        stops.clear();
    }

    private void advance(Entity mob, RushComponent rush, Vector3 pos, Vector3 vel, float delta) {
        rush.dust = false;
        if (rush.phase == RushComponent.Phase.BROKEN) release(mob, rush);
        // None while its time stands still: it stays where it is, wound up as far as it is.
        float passed = TimeStop.delta(mob, delta);
        if (!rush.announced()) {
            rush.cooldown = Math.max(0, rush.cooldown - passed);
            if (rush.cooldown == 0 && passed > 0) begin(mob, rush, pos, vel, delta);
            return;
        }
        vel.x = 0;
        vel.y = 0;
        if (passed == 0 || !Combat.alive(mob)) return;
        if (rush.phase == RushComponent.Phase.WINDUP) {
            rush.windupLeft -= passed;
            if (rush.windupLeft > 0) return;
            rush.phase = RushComponent.Phase.RUNNING;
            Combat.playAttack(mob, rush.dir);
        }
        run(mob, rush, pos, vel, delta);
    }

    /**
     * Starts the wind-up if the mob is free to and chases a hero it can rush at.
     */
    private void begin(Entity mob, RushComponent rush, Vector3 pos, Vector3 vel, float delta) {
        if (!free(mob, pos)) return;
        var target = chased(mob, pos);
        if (target == null) return;
        var def = rush.rush;
        float distance = Vector2.dst(pos.x, pos.y, target.x, target.y);
        // At its very spot there is no direction to go.
        if (distance < def.nearest() || distance > def.length() || distance == 0) return;
        var dir = new Vector2(target.x - pos.x, target.y - pos.y).nor();
        var gravity = mob.getComponent(GravityComponent.class);
        var path = RushPath.of(level, pos, dir, def.length(), def.speed() * delta, Movement.climb(mob),
            gravity.map(GravityComponent::accel).orElse(0f), gravity.isPresent(), delta);
        if (path.length() < SHORTEST || def.needsSight() && path.length() < distance - SHORT) return;

        rush.phase = RushComponent.Phase.WINDUP;
        rush.windup = rush.windupLeft = def.warning() + DRAWN_LATE;
        rush.dir.set(dir);
        rush.end.set(path.end());
        rush.length = rush.left = path.length();
        rush.struck.clear();
        mob.addComponent(CommittedComponent.class, new CommittedComponent());
        rush.braced = !mob.hasComponent(ImmovableComponent.class);
        if (rush.braced) mob.addComponent(ImmovableComponent.class, new ImmovableComponent());
        mob.getComponent(FacingComponent.class).ifPresent(facing -> facing.faceWorld(dir));
        vel.x = 0;
        vel.y = 0;
    }

    /**
     * Whether nothing else keeps the mob busy: it stands on the ground, is not pushed, does not wind up a strike and
     * does not walk back home.
     */
    private boolean free(Entity mob, Vector3 pos) {
        return Combat.alive(mob)
            && !mob.hasComponent(CommittedComponent.class)
            && mob.getComponent(KnockbackComponent.class).filter(KnockbackComponent::active).isEmpty()
            && mob.getComponent(StrikeComponent.class).filter(StrikeComponent::windingUp).isEmpty()
            && mob.getComponent(RoamComponent.class).filter(roam -> roam.returning).isEmpty()
            && mob.getComponent(ChaseAIComponent.class).map(ai -> ai.chasing).orElse(true)
            && Collision.onGround(level, pos);
    }

    /**
     * Where the hero the mob chases stands, picked as {@link io.github.asdru22.fridium.systems.ai.ChaseSystem} does;
     * null when it chases nobody, or a pet or a totem.
     */
    private Vector3 chased(Entity mob, Vector3 pos) {
        var aggro = mob.getComponent(AggroComponent.class).orElse(null);
        Entity target;
        if (aggro != null && !aggro.taunted && aggro.target != null) {
            target = aggro.target;
        } else {
            var foe = targets.foe(mob, pos);
            target = foe == null ? null : foe.entity();
        }
        if (target == null || !target.hasComponent(PlayerComponent.class) || !Combat.alive(target)) return null;
        return target.getComponent(TransformComponent.class).map(t -> t.pos).orElse(null);
    }

    /**
     * Sends the mob one tick further along its line, or ends the rush where it stands.
     */
    private void run(Entity mob, RushComponent rush, Vector3 pos, Vector3 vel, float delta) {
        float climb = Movement.climb(mob);
        var from = new Vector3(pos);
        float step = rush.left <= 0 ? 0
            : RushPath.step(level, pos, rush.dir, Math.min(rush.rush.speed() * delta, rush.left), climb);
        if (step > 0) {
            RushPath.velocity(vel, rush.dir, step, delta);
            rush.left = RushPath.left(rush.left, step);
            rush.dust = Collision.onGround(level, from);
            steps.add(new Step(mob, rush, from, step));
            return;
        }
        // Asked of the level as it is now: what its line ended at may be gone since, or something new stand on it.
        boolean cutShort = rush.left > 0 || rush.length < rush.rush.length();
        var ranInto = cutShort ? RushPath.blocker(level, pos, rush.dir, climb) : null;
        release(mob, rush);
        stops.add(new Stopped(rush.rush.end(), mob, ranInto));
    }

    /**
     * Ends the rush, run or lost: the mob goes back to what it does otherwise, and the cooldown starts.
     */
    private static void release(Entity mob, RushComponent rush) {
        rush.phase = RushComponent.Phase.READY;
        rush.cooldown = rush.rush.cooldown();
        mob.removeComponent(CommittedComponent.class);
        if (rush.braced) mob.removeComponent(ImmovableComponent.class);
        // It stands somewhere else now.
        mob.getComponent(ChaseAIComponent.class).ifPresent(ChaseAIComponent::clearPath);
    }

    /**
     * Hits everyone the mob meets on this tick's step, all of it and not only where it ends, so nobody slips through
     * between two ticks.
     */
    private void strike(World world, Step step) {
        var rush = step.rush;
        Hits.eachTarget(world, hits, step.mob, (target, t) -> {
            // Whoever it hit before may have hurt it back.
            if (!Combat.alive(step.mob) || rush.struck.contains(target)) return;
            if (Math.abs(t.pos.z - step.from.z) > HIT_HEIGHT) return;
            float f = t.pos.x - step.from.x, g = t.pos.y - step.from.y;
            float ahead = f * rush.dir.x + g * rush.dir.y, aside = rush.dir.x * g - rush.dir.y * f;
            // Someone behind it is not in its way, however close.
            if (ahead < 0 || Vector2.len(Math.max(0, ahead - step.length), aside) > rush.rush.halfWidth()) return;
            Combat.attack(step.mob, rng).ifPresent(hit -> {
                rush.struck.add(target);
                var away = new Vector2(rush.dir).rotateDeg(aside < 0 ? -ASIDE : ASIDE);
                hits.land(step.mob, target, hit.scaled(rush.rush.damage()), away, rush.rush.knockback());
            });
        });
    }

    /**
     * What a mob runs this tick: {@code length} tiles from {@code from} along its line.
     */
    private record Step(Entity mob, RushComponent rush, Vector3 from, float length) {
    }

    private record Stopped(RushEnd end, Entity mob, GridPoint2 ranInto) {
        RushEnd.Stop at(World world, Level level, HitResolver hits) {
            return new RushEnd.Stop(world, level, hits, mob, ranInto);
        }
    }
}
