package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.ReturningComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: keeps each {@link ReturningComponent} projectile pointed at whom it returns to, and takes it away once it is
 * there, or if that one dies. Add it right before {@link io.github.asdru22.fridium.systems.physics.PhysicsSystem}, which
 * moves it.
 */
public final class ReturningArrowSystem implements GameSystem {
    /**
     * Tiles from the middle of whom it returns to at which it is there.
     */
    private static final float THERE = 0.4f;

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ReturningComponent.class, TransformComponent.class, (e, returning, at) -> {
            var home = returning.to().getComponent(TransformComponent.class).filter(t -> Combat.alive(returning.to()));
            if (home.isEmpty()) {
                world.despawn(e);
                return;
            }
            var velocity = Launch.straightAt(at.pos, home.get().pos, returning.speed());
            float height = home.get().pos.z + Launch.HEIGHT - at.pos.z;
            float df = home.get().pos.x - at.pos.x, dg = home.get().pos.y - at.pos.y;
            // Never past it: it would turn on the spot.
            float reach = Math.max(THERE, returning.speed() * delta);
            if (df * df + dg * dg + height * height <= reach * reach) world.despawn(e);
            else point(e, velocity);
        });
    }

    private static void point(Entity e, Vector3 velocity) {
        e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(velocity));
        if (velocity.x != 0 || velocity.y != 0)
            e.getComponent(ProjectileComponent.class).ifPresent(p -> p.dir.set(velocity.x, velocity.y).nor());
    }
}
