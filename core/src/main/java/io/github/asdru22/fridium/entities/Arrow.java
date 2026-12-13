package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;

/**
 * A server-side arrow, shot or rained from the sky, that {@link ProjectileSystem} lands. Clients add its sprite and
 * shadow.
 */
public final class Arrow {
    /**
     * Tiles per second squared pulling arrows down: lower than actors', so arrows fly flat and far.
     */
    public static final float GRAVITY = 12;

    private Arrow() {
    }

    /**
     * Spawns an arrow at {@code start} flying at {@code vel}, pushing what it hits by {@code knockback} tiles along
     * {@code dir}. It deals {@code hit}, or the shooter's own attack if {@code hit} is null. Call outside
     * {@link World} iteration.
     */
    public static Entity spawn(World world, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir, float knockback,
                               Hit hit) {
        var velocity = new VelocityComponent();
        velocity.v.set(vel);
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(start.x, start.y, start.z))
            .addComponent(VelocityComponent.class, velocity)
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(ProjectileComponent.class, new ProjectileComponent(shooter, dir, knockback, hit))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ARROW));
    }
}
