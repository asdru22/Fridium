package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.SplittableRandom;

/**
 * Server side: decides where each {@link RoamComponent} mob wanders while it chases nobody: a random walkable point
 * within its radius of home, then a wait of {@link #MIN_WAIT} to {@link #MAX_WAIT} seconds, then another point. A mob
 * farther than its radius plus its {@code loseRange} from home, and not angry ({@link AggroComponent}), walks home and
 * ignores foes until it gets there; its health stays as it is. {@link ChaseSystem} does the walking, so add this
 * before it.
 */
public final class RoamSystem implements GameSystem {
    static final float MIN_WAIT = 1;
    static final float MAX_WAIT = 4;
    /**
     * Tiles from its destination where a mob counts as there.
     */
    static final float ARRIVED = 0.3f;
    /**
     * Random points tried each time a mob picks where to go; with none walkable it waits and tries again.
     */
    private static final int TRIES = 8;
    /**
     * Seconds of walking allowed per tile of straight distance, before a mob that cannot get there gives up.
     */
    private static final float SECONDS_PER_TILE = 2;
    private static final float MIN_WALK_SECONDS = 3;

    private final NavGrids grids;
    private final SplittableRandom rng;

    public RoamSystem(NavGrids grids, SplittableRandom rng) {
        this.grids = grids;
        this.rng = rng;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(RoamComponent.class, TransformComponent.class, (e, roam, t) -> {
            var ai = e.getComponent(ChaseAIComponent.class).orElse(null);
            if (ai == null || e.hasComponent(DyingComponent.class) || e.hasComponent(CommittedComponent.class)) return;
            if (e.getComponent(AggroComponent.class).map(a -> a.target != null).orElse(false)) {
                roam.walking = false;
                roam.returning = false;
                return;
            }
            var pos = t.pos;
            float fromHome = Vector2.dst(pos.x, pos.y, roam.home.x, roam.home.y);
            if (!roam.returning && fromHome > roam.radius + ai.loseRange) {
                walkTo(roam, pos.x, pos.y, roam.home.x, roam.home.y);
                roam.returning = true;
                return;
            }
            // After the leash, which holds one that chases too.
            if (!roam.returning && ai.chasing) {
                roam.walking = false;
                return;
            }
            if (roam.walking) {
                roam.timer -= delta;
                boolean arrived = Vector2.dst(pos.x, pos.y, roam.destination.x, roam.destination.y) < ARRIVED;
                if (arrived || roam.timer <= 0) roam.stop(pause());
                return;
            }
            roam.timer -= delta;
            if (roam.timer > 0) return;
            pick(grids.of(HitboxComponent.of(e)), roam, pos.x, pos.y, Movers.climb(e));
        });
    }

    /**
     * Sends the mob to a random point within its radius of home where it has room to stand, or it would push against what
     * is beside it until it gives up; has it wait again if none was found.
     */
    private void pick(NavGrid grid, RoamComponent roam, float f, float g, float climb) {
        for (int i = 0; i < TRIES; i++) {
            // Uniform over the disc: the square root keeps points from bunching at the centre.
            double angle = rng.nextDouble(Math.PI * 2);
            double distance = roam.radius * Math.sqrt(rng.nextDouble());
            float tf = roam.home.x + (float) (Math.cos(angle) * distance);
            float tg = roam.home.y + (float) (Math.sin(angle) * distance);
            if (!grid.roomAt(tf, tg, climb)) continue;
            walkTo(roam, f, g, tf, tg);
            return;
        }
        roam.stop(pause());
    }

    private static void walkTo(RoamComponent roam, float f, float g, float tf, float tg) {
        float seconds = Math.max(MIN_WALK_SECONDS, Vector2.dst(f, g, tf, tg) * SECONDS_PER_TILE);
        roam.walkTo(tf, tg, seconds);
    }

    private float pause() {
        return (float) rng.nextDouble(MIN_WAIT, MAX_WAIT);
    }
}
