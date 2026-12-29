package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Turns entities toward their horizontal movement. Standing still keeps the last direction, and so does a one-shot
 * action such as an attack, so the attacker keeps facing where it struck while it walks. One with a
 * {@link FaceAimComponent} turns toward its aim instead, moving or not.
 */
public final class FacingSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(VelocityComponent.class, FacingComponent.class, (e, vel, facing) -> {
            if (e.getComponent(AnimatorComponent.class).map(AnimatorComponent::oneShot).orElse(false)) return;
            var aim = e.getComponent(AimComponent.class);
            if (aim.isPresent() && e.hasComponent(FaceAimComponent.class)) {
                facing.faceWorld(aim.get().dir);
                return;
            }
            facing.direction = facing.direction.towardWorld(vel.v.x, vel.v.y);
        });
    }
}
