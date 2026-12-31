package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Movement;

/**
 * What the components of an entity say of how it moves, for {@link Movement} and path finding, which know no components.
 * The server and the client's prediction both read it here, so they move the same body the same way.
 */
public final class Movers {
    private Movers() {
    }

    /**
     * From the entity's {@link WasdMovementComponent}, {@link JumpComponent}, {@link GravityComponent} and
     * {@link HitboxComponent}.
     */
    public static Movement.Params of(Entity e) {
        return new Movement.Params(
            e.getComponent(WasdMovementComponent.class).map(w -> w.speed).orElse(0f),
            e.getComponent(JumpComponent.class).map(j -> j.speed).orElse(0f),
            e.getComponent(JumpComponent.class).map(j -> j.airJumps).orElse(0),
            e.getComponent(GravityComponent.class).map(GravityComponent::accel).orElse(0f),
            HitboxComponent.of(e));
    }

    /**
     * Highest step, in blocks, the entity gets up without a jump on purpose: as high as its {@link HopComponent} hops,
     * else what it walks up, {@link Collision#STEP_UP}. For pathfinding.
     */
    public static float climb(Entity e) {
        return e.getComponent(HopComponent.class).map(HopComponent::maxStep).orElse(Collision.STEP_UP);
    }
}
