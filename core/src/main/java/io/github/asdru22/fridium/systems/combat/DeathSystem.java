package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * When an entity's {@link HealthComponent} reaches 0, gives it {@link DyingComponent} and takes away its controls.
 * Despawns it once the dying animation ends. Knockback keeps sliding the body while it fades. Clients see the
 * {@link DyingComponent} in snapshots and play the fade and the particle burst themselves.
 */
public final class DeathSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(HealthComponent.class, (e, h) -> {
            if (!h.isDead()) return;
            var dying = e.getComponent(DyingComponent.class);
            if (dying.isPresent()) {
                dying.get().tick(delta);
                if (dying.get().finished()) world.despawn(e);
                return;
            }
            e.addComponent(DyingComponent.class, new DyingComponent())
                .removeComponent(WasdMovementComponent.class)
                .removeComponent(JumpComponent.class)
                .removeComponent(MeleeAttackComponent.class)
                .removeComponent(RangedAttackComponent.class)
                .removeComponent(DashComponent.class)
                .removeComponent(MouseAimComponent.class);
            e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, Math.min(v.v.z, 0)));
        });
    }
}
