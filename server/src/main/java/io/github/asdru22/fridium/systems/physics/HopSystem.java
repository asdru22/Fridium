package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * Starts a {@link HopComponent} entity's hop when, standing on the ground, its velocity this tick would walk it into a
 * step it cannot walk up but can hop up. Runs after whatever sets the walking velocity and before {@link PhysicsSystem}.
 */
public final class HopSystem implements GameSystem {
    private final Level level;

    public HopSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HopComponent.class, TransformComponent.class, (e, hop, t) -> e.getComponent(VelocityComponent.class).ifPresent(vel -> {
            var pos = t.pos;
            var body = HitboxComponent.of(e);
            if (!Collision.onGround(level, body, pos)) return;
            float df = vel.v.x * delta, dg = vel.v.y * delta;
            // Per axis, like Collision.slide: blocked along one axis is enough to hop.
            if (climbable(body, pos.x + df, pos.y, pos.z, hop) || climbable(body, pos.x, pos.y + dg, pos.z, hop))
                vel.v.z = hop.speed();
        }));
    }

    /**
     * True if (f, g) is blocked by a step too high to walk up but low enough to hop up.
     */
    private boolean climbable(Hitbox body, float f, float g, float h, HopComponent hop) {
        return !Collision.fits(level, body, f, g, h, Collision.STEP_UP)
            && Collision.fits(level, body, f, g, h, hop.maxStep());
    }
}
