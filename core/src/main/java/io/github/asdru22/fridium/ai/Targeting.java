package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The living {@link PlayerComponent} entities, for enemies to pick the nearest. Call {@link #refresh} once per frame,
 * then {@link #nearest} for each enemy, so the players are collected once and not once per enemy.
 */
public final class Targeting {
    private final List<Target> players = new ArrayList<>();

    /**
     * Collects the players that are alive now.
     */
    public void refresh(World world) {
        players.clear();
        world.eachEntity(PlayerComponent.class, TransformComponent.class, (e, p, t) -> {
            if (Combat.alive(e)) players.add(new Target(e, t.pos));
        });
    }

    /**
     * The living player nearest to {@code pos} on the floor, or null if none is alive.
     */
    public Target nearest(Vector3 pos) {
        Target best = null;
        float bestDist = Float.POSITIVE_INFINITY;
        for (var p : players) {
            float d = Vector2.dst2(pos.x, pos.y, p.pos.x, p.pos.y);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    /**
     * A living player and its position, which stays live: it is the player's own vector.
     */
    public record Target(Entity entity, Vector3 pos) {
    }
}
