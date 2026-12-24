package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;

import java.util.random.RandomGenerator;

/**
 * Runs {@link StrikeComponent}s: an enemy or pet within reach of its foe ({@link Targeting#foe}: the nearest living
 * one, or its taunter alone while taunted) turns to it and winds up, standing still; when the wind-up ends and that foe is in reach, the hit lands through
 * {@link HitResolver#land}, with the
 * same feedback as the player's hits. Enemies so strike heroes and pets, and pets strike enemies. Dying cancels a
 * wind-up; being knocked back does not, so a creature under steady hits can still strike back. Add it after
 * {@link ChaseSystem}, so the wind-up's standstill wins over the chase velocity.
 */
public final class StrikeSystem implements GameSystem {
    private final RandomGenerator rng;
    private final HitResolver hits;
    private final Targeting targets = new Targeting();

    public StrikeSystem(RandomGenerator rng, HitResolver hits) {
        this.rng = rng;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        targets.refresh(world);

        world.eachEntity(StrikeComponent.class, TransformComponent.class, (e, attack, t) -> {
            attack.timer = Math.max(0, attack.timer - delta);
            // A mob walking back home ignores foes until it gets there, as it does when chasing.
            boolean returning = e.getComponent(RoamComponent.class).map(roam -> roam.returning).orElse(false);
            var foe = returning ? null : targets.foe(e, t.pos);
            // Knockback does not cancel or block a wind-up: otherwise steady hits keep an enemy from ever striking back.
            if (e.hasComponent(DyingComponent.class) || foe == null) {
                attack.windupLeft = -1;
                return;
            }
            var offset = new Vector2(foe.pos().x - t.pos.x, foe.pos().y - t.pos.y);
            boolean inReach = offset.len() <= attack.reach;

            if (!attack.windingUp()) {
                if (!inReach || attack.timer > 0) return;
                attack.windupLeft = attack.windup;
                Combat.playAttack(e, offset);
            }

            e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, v.v.z));
            attack.windupLeft -= delta;
            if (attack.windingUp()) return;

            attack.windupLeft = -1;
            attack.timer = attack.cooldown;
            if (!inReach || !hits.canHit(e, foe.entity())) return;
            var away = offset.isZero() ? new Vector2(1, 0) : offset;
            Combat.attack(e, rng).ifPresent(hit -> hits.land(e, foe.entity(), hit, away, attack.knockback));
        });
    }
}
