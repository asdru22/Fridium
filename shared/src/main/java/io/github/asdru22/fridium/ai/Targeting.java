package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Gap;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * The living entities on a {@link Team}, for AI to pick the nearest foe. Call {@link #refresh} once per frame, then
 * {@link #nearestHostile} for each entity that looks for one, so they are collected once and not once per seeker.
 * Foes with a {@link HiddenComponent} are left out of every hostile query, except for a mob angry with them
 * ({@link AggroComponent}); allies still see them.
 */
public final class Targeting {
    private final List<Target> living = new ArrayList<>();

    /**
     * Collects every entity with a team and health that is alive now. Totems have health, so foes go
     * after them like after anyone else. What has no health cannot be hit, so nobody goes after it.
     */
    public void refresh(World world) {
        living.clear();
        world.eachEntity(TeamComponent.class, TransformComponent.class, (e, team, t) -> {
            if (e.hasComponent(HealthComponent.class) && Combat.alive(e))
                living.add(new Target(e, team.team(), t.pos, HitboxComponent.of(e), e.hasComponent(HiddenComponent.class)));
        });
    }

    /**
     * The living entity of another team than {@code team} whose body is nearest to {@code from}, or null if there is none.
     * A hidden one counts only if it is {@code angryWith}, which may be null.
     */
    private Target nearestHostile(Team team, Vector3 from, Entity angryWith) {
        Target best = null;
        float bestDist = Float.POSITIVE_INFINITY;
        for (var candidate : living) {
            if (candidate.team == team) continue;
            if (candidate.hidden && candidate.entity != angryWith) continue;
            float d = candidate.gap(from).length();
            if (d < bestDist) {
                bestDist = d;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * The foe nearest to the middle of {@code seeker}, standing at {@code pos}, by its {@link TeamComponent}, or null if it has no team or no foe is alive. A
     * hidden foe counts only if {@code seeker} is angry with it, so a mob hit by it strikes back.
     */
    public Target nearestHostile(Entity seeker, Vector3 pos) {
        var angryWith = seeker.getComponent(AggroComponent.class).map(a -> a.target).orElse(null);
        var from = HitboxComponent.middle(seeker, pos);
        return seeker.getComponent(TeamComponent.class).map(t -> nearestHostile(t.team(), from, angryWith)).orElse(null);
    }

    /**
     * The foe {@code seeker} goes to hit: its taunter while it is taunted ({@link AggroComponent#taunted}), however far,
     * else {@link #nearestHostile}. Ask this rather than the nearest wherever a taunt must hold, so that walking and
     * striking agree on it.
     */
    public Target foe(Entity seeker, Vector3 pos) {
        var aggro = seeker.getComponent(AggroComponent.class).orElse(null);
        if (aggro != null && aggro.taunted) {
            for (var candidate : living) {
                if (candidate.entity == aggro.target) return candidate;
            }
        }
        return nearestHostile(seeker, pos);
    }

    /**
     * {@code foe}, whom {@code seeker} picked before, if it may still go for it however near others are now: it is alive,
     * {@code seeker} sees it or is angry with it, and no one else taunts {@code seeker}. Null otherwise.
     */
    public Target still(Entity seeker, Entity foe) {
        var aggro = seeker.getComponent(AggroComponent.class).orElse(null);
        boolean angry = aggro != null && aggro.target == foe;
        if (aggro != null && aggro.taunted && !angry) return null;
        for (var candidate : living) {
            if (candidate.entity == foe) return candidate.hidden && !angry ? null : candidate;
        }
        return null;
    }

    /**
     * {@code e} as it was at {@link #refresh}, hidden or not; null if it was not alive then.
     */
    public Target of(Entity e) {
        for (var candidate : living) if (candidate.entity == e) return candidate;
        return null;
    }

    /**
     * Puts the entity first whose body is nearest to {@code at}; of those {@code at} is inside of, that whose middle is. So
     * whoever the cursor is on comes first, as the aim is then its middle.
     */
    public static Comparator<Entity> nearestTo(Vector3 at) {
        return Comparator.<Entity>comparingDouble(e -> gap(e, at).length())
            .thenComparingDouble(e -> HitboxComponent.middle(e, feet(e)).dst2(at));
    }

    /**
     * What is between {@code from} and the body of {@code e}, which must stand somewhere.
     */
    public static Gap gap(Entity e, Vector3 from) {
        return HitboxComponent.of(e).gap(from, feet(e));
    }

    private static Vector3 feet(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    /**
     * Calls {@code visit} with every living entity on the team of {@code self} that {@code reach} around {@code from}
     * reaches, {@code self} included if it has health. Nothing if {@code self} has no team. What {@code self} does
     * itself is measured from its middle ({@link HitboxComponent#middle}).
     */
    public void eachAlly(Entity self, Vector3 from, ReachShape reach, Consumer<Entity> visit) {
        var team = self.getComponent(TeamComponent.class);
        if (team.isEmpty()) return;
        for (var candidate : living) {
            if (candidate.team != team.get().team()) continue;
            if (reach.reaches(candidate.gap(from))) visit.accept(candidate.entity);
        }
    }

    /**
     * Calls {@code visit} with every living, not hidden entity of another team than {@code self} that {@code reach}
     * around {@code from} reaches. Nothing if {@code self} has no team.
     */
    public void eachHostile(Entity self, Vector3 from, ReachShape reach, Consumer<Entity> visit) {
        var team = self.getComponent(TeamComponent.class);
        if (team.isEmpty()) return;
        for (var candidate : living) {
            if (candidate.team == team.get().team() || candidate.hidden) continue;
            if (reach.reaches(candidate.gap(from))) visit.accept(candidate.entity);
        }
    }

    /**
     * A living entity, its team, its position, which stays live: it is the entity's own vector, its body, and whether it
     * was {@link HiddenComponent hidden} at {@link #refresh}.
     */
    public record Target(Entity entity, Team team, Vector3 pos, Hitbox hitbox, boolean hidden) {
        /**
         * What is between {@code from} and its body where it stands now.
         */
        public Gap gap(Vector3 from) {
            return hitbox.gap(from, pos);
        }
    }
}
