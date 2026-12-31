package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.combat.StrikeBlow;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Movement;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Runs {@link StrikeComponent}s: an enemy or pet within reach of its foe ({@link Targeting#foe}: the nearest living
 * one, or its taunter alone while taunted) turns to it and winds up, standing still; when the wind-up ends and that foe is in reach, its
 * {@link StrikeBlow} is delivered, whose hits land through {@link HitResolver#land}, with the
 * same feedback as the player's hits. A blow that does not {@link StrikeBlow#landsAtOnce land at once} is delivered even
 * if the foe got out of reach. A blow that {@link StrikeBlow#needsSight needs sight} only starts with it. Enemies so strike heroes and pets, and pets strike enemies. Dying cancels a
 * wind-up; being knocked back does not, so a creature under steady hits can still strike back. Add it after
 * {@link ChaseSystem}, so the wind-up's standstill wins over the chase velocity.
 */
public final class StrikeSystem implements GameSystem {
    private final RandomGenerator rng;
    private final HitResolver hits;
    private final Targeting targets = new Targeting();

    /**
     * Tells whether a striker sees its foe; null on open ground, where it always does.
     */
    private final NavGrid grid;
    /**
     * Blows to deliver after iterating, because one may spawn a projectile.
     */
    private final List<StrikeBlow> blows = new ArrayList<>();
    private final List<StrikeBlow.Delivery> deliveries = new ArrayList<>();

    /**
     * Strikes on open ground, where no wall hides a foe.
     */
    public StrikeSystem(RandomGenerator rng, HitResolver hits) {
        this(rng, hits, null);
    }

    public StrikeSystem(RandomGenerator rng, HitResolver hits, NavGrid grid) {
        this.rng = rng;
        this.hits = hits;
        this.grid = grid;
    }

    @Override
    public void update(World world, float delta) {
        targets.refresh(world);

        world.eachEntity(StrikeComponent.class, TransformComponent.class, (e, attack, t) -> {
            float passed = Pace.delta(e, delta);
            attack.timer = Math.max(0, attack.timer - passed);
            // A mob walking back home ignores foes until it gets there, as it does when chasing.
            boolean returning = e.getComponent(RoamComponent.class).map(roam -> roam.returning).orElse(false);
            // Once it winds up it stays with that foe, who alone was warned.
            var foe = returning ? null : attack.windingUp() ? targets.still(e, attack.target) : targets.foe(e, t.pos);
            // Knockback does not cancel or block a wind-up: otherwise steady hits keep an enemy from ever striking back.
            if (e.hasComponent(DyingComponent.class) || e.hasComponent(CommittedComponent.class) || foe == null) {
                attack.windupLeft = -1;
                return;
            }
            var offset = new Vector2(foe.pos().x - t.pos.x, foe.pos().y - t.pos.y);
            boolean inReach = foe.gap(HitboxComponent.middle(e, t.pos)).length() <= attack.reach;

            if (!attack.windingUp()) {
                if (!inReach || attack.timer > 0) return;
                if (attack.blow.needsSight() && grid != null
                    && !grid.lineOfSight(t.pos, foe.pos().x, foe.pos().y, Movement.climb(e))) return;
                attack.windupLeft = attack.windup;
                attack.target = foe.entity();
                Combat.playAttack(e, offset);
            }

            e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, v.v.z));
            attack.windupLeft -= passed;
            if (attack.windingUp()) return;

            attack.windupLeft = -1;
            attack.timer = Combat.cooldown(e, attack.cooldown);
            if (attack.blow.landsAtOnce() && !inReach || !deliverable(attack.blow, e, foe.entity())) return;
            blows.add(attack.blow);
            deliveries.add(new StrikeBlow.Delivery(world, e, foe.entity(), offset, attack.knockback, hits, rng));
        });

        for (int i = 0; i < blows.size(); i++) {
            var delivery = deliveries.get(i);
            // Asked again: an earlier blow this tick may have changed it.
            if (deliverable(blows.get(i), delivery.striker(), delivery.target())) blows.get(i).deliver(delivery);
        }
        blows.clear();
        deliveries.clear();
    }

    /**
     * Whether {@code striker} may deliver {@code blow} to {@code target} now. Invulnerability frames only stop one that
     * lands at once: they are over by the time a shot arrives, or it is checked again there.
     */
    private boolean deliverable(StrikeBlow blow, Entity striker, Entity target) {
        return blow.landsAtOnce() ? hits.canHit(striker, target) : hits.canFollowUp(striker, target);
    }
}
