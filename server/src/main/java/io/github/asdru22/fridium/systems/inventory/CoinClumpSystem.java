package io.github.asdru22.fridium.systems.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.net.OwnerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Server side: piles of coins of the same player that lie near each other slide together into one, the smaller to the
 * larger, so a fight leaves a few piles rather than coins all over the floor. Only over ground with no more than a step
 * on the way, so none slides into a hole or off a ledge its player may not reach. Add it right before physics, which
 * moves the piles.
 */
public final class CoinClumpSystem implements GameSystem {
    /**
     * Tiles within which a pile is drawn to another.
     */
    static final float RADIUS = 3;
    /**
     * Tiles per second a pile slides.
     */
    private static final float SPEED = 5;
    /**
     * Tiles between two piles at which they become one.
     */
    private static final float JOIN = 0.15f;
    /**
     * Tiles between the points of the way looked at.
     */
    private static final float STEP = 0.1f;

    private final Ground level;
    /**
     * Piles that lie on the floor this tick, the largest first, refilled each update.
     */
    private final List<Pile> piles = new ArrayList<>();

    public CoinClumpSystem(Ground level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        piles.clear();
        world.eachEntity(CoinComponent.class, TransformComponent.class, (e, coins, at) -> {
            if (coins.taken || coins.delay > 0 || !Collision.onGround(level, Hitbox.THING, at.pos)) return;
            piles.add(new Pile(e, coins, at.pos, e.getComponent(OwnerComponent.class).orElse(null)));
        });
        // Of two alike the one that came first stays, as the sort keeps their order: no two ever go to each other.
        piles.sort(Comparator.comparingInt((Pile pile) -> pile.coins.amount).reversed());
        for (int i = 1; i < piles.size(); i++) {
            var pile = piles.get(i);
            var to = nearestLarger(i);
            if (to == null) continue;
            if (Reach.within(pile.at, to.at, JOIN)) {
                to.coins.amount += pile.coins.amount;
                pile.coins.taken = true;
                world.despawn(pile.entity);
            } else {
                var way = new Vector3(to.at).sub(pile.at);
                way.z = 0;
                float distance = way.len();
                way.scl(Math.min(SPEED, distance / delta) / Math.max(distance, Collision.EPSILON));
                pile.entity.getComponent(VelocityComponent.class).ifPresent(velocity -> velocity.v.set(way));
            }
        }
    }

    /**
     * The nearest pile before the {@code index}th that it can slide to; null for none.
     */
    private Pile nearestLarger(int index) {
        var pile = piles.get(index);
        Pile nearest = null;
        float reach = RADIUS;
        for (var other : piles.subList(0, index)) {
            if (other.coins.taken || !Objects.equals(other.owner, pile.owner) || !Reach.within(pile.at, other.at, reach)
                || !wayFree(pile.at, other.at)) continue;
            nearest = other;
            reach = pile.at.dst(other.at);
        }
        return nearest;
    }

    /**
     * Whether a pile gets from {@code from} to {@code to} in a straight line, never more than a step up or down at once.
     */
    private boolean wayFree(Vector3 from, Vector3 to) {
        float h = from.z;
        int steps = Math.max(1, (int) Math.ceil(from.dst(to) / STEP));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            float floor = Collision.step(level, Hitbox.THING, from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, h,
                Collision.STEP_UP);
            if (Float.isNaN(floor) || h - floor > Collision.STEP_UP + Collision.EPSILON) return false;
            h = floor;
        }
        // Not to one on a bridge from under it.
        return Math.abs(h - to.z) <= Collision.STEP_UP + Collision.EPSILON;
    }

    private record Pile(Entity entity, CoinComponent coins, Vector3 at, OwnerComponent owner) {
    }
}
