package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The living entities on a {@link Team}, for AI to pick the nearest foe. Call {@link #refresh} once per frame, then
 * {@link #nearestHostile} for each entity that looks for one, so they are collected once and not once per seeker.
 */
public final class Targeting {
    private final List<Target> living = new ArrayList<>();

    /**
     * Collects every entity with a team and health that is alive now. Entities without health, such as totems, cannot
     * be hit, so nobody goes after them.
     */
    public void refresh(World world) {
        living.clear();
        world.eachEntity(TeamComponent.class, TransformComponent.class, (e, team, t) -> {
            if (e.hasComponent(HealthComponent.class) && Combat.alive(e)) living.add(new Target(e, team.team(), t.pos));
        });
    }

    /**
     * The living entity of another team than {@code team} nearest to {@code pos} on the floor, or null if there is none.
     */
    public Target nearestHostile(Team team, Vector3 pos) {
        Target best = null;
        float bestDist = Float.POSITIVE_INFINITY;
        for (var candidate : living) {
            if (candidate.team == team) continue;
            float d = Vector2.dst2(pos.x, pos.y, candidate.pos.x, candidate.pos.y);
            if (d < bestDist) {
                bestDist = d;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * The nearest foe of {@code seeker}, by its {@link TeamComponent}, or null if it has no team or no foe is alive.
     */
    public Target nearestHostile(Entity seeker, Vector3 pos) {
        return seeker.getComponent(TeamComponent.class).map(t -> nearestHostile(t.team(), pos)).orElse(null);
    }

    /**
     * Calls {@code visit} with every living entity on the team of {@code self} within {@code radius} tiles of
     * {@code pos} on the floor, {@code self} included if it has health. Nothing if {@code self} has no team.
     */
    public void eachAlly(Entity self, Vector3 pos, float radius, Consumer<Entity> visit) {
        var team = self.getComponent(TeamComponent.class);
        if (team.isEmpty()) return;
        for (var candidate : living) {
            if (candidate.team != team.get().team()) continue;
            if (Vector2.dst(pos.x, pos.y, candidate.pos.x, candidate.pos.y) <= radius) visit.accept(candidate.entity);
        }
    }

    /**
     * Calls {@code visit} with every living entity of another team than {@code self} within {@code radius} tiles of
     * {@code pos} on the floor. Nothing if {@code self} has no team.
     */
    public void eachHostile(Entity self, Vector3 pos, float radius, Consumer<Entity> visit) {
        var team = self.getComponent(TeamComponent.class);
        if (team.isEmpty()) return;
        for (var candidate : living) {
            if (candidate.team == team.get().team()) continue;
            if (Vector2.dst(pos.x, pos.y, candidate.pos.x, candidate.pos.y) <= radius) visit.accept(candidate.entity);
        }
    }

    /**
     * A living entity, its team and its position, which stays live: it is the entity's own vector.
     */
    public record Target(Entity entity, Team team, Vector3 pos) {
    }
}
