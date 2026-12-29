package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.IntConsumer;

/**
 * When an entity's {@link HealthComponent} reaches 0, gives it {@link DyingComponent} and takes away its controls:
 * every {@link ControlComponent}.
 * Despawns it once the dying animation ends. Knockback keeps sliding the body while it fades. Clients see the
 * {@link DyingComponent} in snapshots and play the fade and the particle burst themselves. A hero's death is told,
 * by its player's connection id, to whoever listens, once, as it starts.
 */
public final class DeathSystem implements GameSystem {
    private final IntConsumer heroDied;

    /**
     * Tells nobody of heroes dying.
     */
    public DeathSystem() {
        this(connection -> {
        });
    }

    /**
     * Calls {@code heroDied} with the connection id of each hero's player as the hero starts dying.
     */
    public DeathSystem(IntConsumer heroDied) {
        this.heroDied = heroDied;
    }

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
                .removeComponents(ControlComponent.class);
            e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, Math.min(v.v.z, 0)));
            e.getComponent(ClientConnectionComponent.class).ifPresent(c -> heroDied.accept(c.connectionId()));
        });
    }
}
