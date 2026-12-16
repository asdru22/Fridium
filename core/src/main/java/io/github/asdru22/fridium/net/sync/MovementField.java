package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A hero's walking speed and jump speed, so the client predicts its own hero with the speeds the server moves it with,
 * items and effects included. Only the own hero has the components on the client; other replicas ignore it.
 */
final class MovementField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(WasdMovementComponent.class).ifPresent(w -> s.moveSpeed = w.speed);
        e.getComponent(JumpComponent.class).ifPresent(j -> s.jumpSpeed = j.speed);
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // Read at the drawn tick, a few ticks behind the server: a change costs one small correction, which
        // prediction already smooths.
        e.getComponent(WasdMovementComponent.class).ifPresent(w -> w.speed = b.moveSpeed);
        e.getComponent(JumpComponent.class).ifPresent(j -> j.speed = b.jumpSpeed);
    }
}
