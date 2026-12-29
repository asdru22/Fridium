package io.github.asdru22.fridium.combat.spawn;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: turns a {@link ProjectileDef} into a flying entity that
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem} lands. Clients add its sprite and shadow.
 */
public final class ProjectileSpawner {
    private ProjectileSpawner() {
    }

    /**
     * Spawns {@code def} at {@code start} flying at {@code vel}, pushing what it hits by {@code knockback} tiles along
     * {@code dir}. It deals {@code hit}, or the shooter's own attack if {@code hit} is null. Call outside {@link World}
     * iteration.
     */
    public static Entity spawn(World world, ProjectileDef def, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir,
                               float knockback, Hit hit) {
        var velocity = new VelocityComponent();
        velocity.v.set(vel);
        var e = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(start.x, start.y, start.z))
            .addComponent(VelocityComponent.class, velocity)
            .addComponent(ProjectileComponent.class, new ProjectileComponent(shooter, def, dir, knockback, hit))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.PROJECTILE, def.style().name(), def.scale()));
        if (def.gravity() != 0) e.addComponent(GravityComponent.class, new GravityComponent(def.gravity()));
        return e;
    }
}
