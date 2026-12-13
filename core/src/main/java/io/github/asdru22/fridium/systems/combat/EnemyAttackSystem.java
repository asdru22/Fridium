package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.EnemyAttackComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;

import java.util.random.RandomGenerator;

/**
 * Runs {@link EnemyAttackComponent}s: an enemy within reach of its nearest living {@link PlayerComponent} turns to it and winds
 * up, standing still; when the wind-up ends and the nearest player is in reach, the hit lands through {@link Combat#land}, with the
 * same feedback as the player's hits. Dying cancels a wind-up; being knocked back does not, so an enemy under steady
 * hits can still strike back. Add it after
 * {@link ChaseSystem}, so the wind-up's standstill wins over the chase velocity.
 */
public final class EnemyAttackSystem implements GameSystem {
    private final RandomGenerator rng;
    private final Targeting players = new Targeting();

    public EnemyAttackSystem(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public void update(World world, float delta) {
        players.refresh(world);

        world.eachEntity(EnemyAttackComponent.class, TransformComponent.class, (e, attack, t) -> {
            attack.timer = Math.max(0, attack.timer - delta);
            var player = players.nearest(t.pos);
            // Knockback does not cancel or block a wind-up: otherwise steady hits keep an enemy from ever striking back.
            if (e.hasComponent(DyingComponent.class) || player == null) {
                attack.windupLeft = -1;
                return;
            }
            var offset = new Vector2(player.pos().x - t.pos.x, player.pos().y - t.pos.y);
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
            if (!inReach || !Hits.hittable(e, player.entity())) return;
            var away = offset.isZero() ? new Vector2(1, 0) : offset;
            Combat.attack(e, rng).ifPresent(hit -> Hits.land("enemy", player.entity(), hit, away, attack.knockback));
        });
    }
}
