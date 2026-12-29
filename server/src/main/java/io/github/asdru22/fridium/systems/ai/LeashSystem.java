package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: keeps pets ({@link FollowOwnerComponent}) by their owner. A pet farther than its leash from its owner
 * is brought to the owner's spot and drops what it was chasing. A pet whose owner died or left dies too, through
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}: the owner's next hero starts without it. Add it before
 * {@link ChaseSystem}, so a brought-back pet steers from where it lands.
 */
public final class LeashSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(FollowOwnerComponent.class, TransformComponent.class, (pet, follow, t) -> {
            if (pet.hasComponent(DyingComponent.class)) return;
            var owner = follow.owner();
            if (!world.contains(owner) || !Combat.alive(owner)) {
                pet.getComponent(HealthComponent.class).ifPresent(h -> h.set(0));
                return;
            }
            owner.getComponent(TransformComponent.class).ifPresent(o -> {
                if (Vector2.dst(t.pos.x, t.pos.y, o.pos.x, o.pos.y) <= follow.leash()) return;
                t.pos.set(o.pos);
                pet.getComponent(VelocityComponent.class).ifPresent(v -> v.v.setZero());
                pet.getComponent(ChaseAIComponent.class).ifPresent(ai -> {
                    ai.chasing = false;
                    ai.clearPath();
                });
            });
        });
    }
}
