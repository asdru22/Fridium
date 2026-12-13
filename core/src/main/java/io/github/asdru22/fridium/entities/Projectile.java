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
 * A kind of server-side projectile, such as {@link Arrow#TYPE}, that {@link ProjectileSystem} lands. Immutable: derive
 * variants with {@link #piercing} and {@link #splash}, e.g. {@code Arrow.TYPE.piercing(2).splash(1)}.
 *
 * @param look   name of the sprite clients draw it with, such as {@code "arrow"}
 * @param scale  sprite and shadow size, 1 for normal
 * @param gravity tiles per second squared pulling it down; 0 flies straight
 * @param pierce how many more targets it flies through after the first; 0 stops at the first
 * @param splash radius in tiles around each target it hits where others take the same hit; 0 for none. Only hits on
 *               targets splash, not hitting the ground or a wall.
 * @param sticks whether it stays stuck in the ground or a wall for a moment, like an arrow, or vanishes at once, like
 *               a bolt of light
 */
public record Projectile(String look, float scale, float gravity, int pierce, float splash, boolean sticks) {
    public Projectile piercing(int pierce) {
        return new Projectile(look, scale, gravity, pierce, splash, sticks);
    }

    public Projectile splash(float splash) {
        return new Projectile(look, scale, gravity, pierce, splash, sticks);
    }

    /**
     * Spawns this projectile at {@code start} flying at {@code vel}, pushing what it hits by {@code knockback} tiles
     * along {@code dir}. It deals {@code hit}, or the shooter's own attack if {@code hit} is null. Call outside
     * {@link World} iteration.
     */
    public Entity spawn(World world, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir, float knockback, Hit hit) {
        var velocity = new VelocityComponent();
        velocity.v.set(vel);
        var e = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(start.x, start.y, start.z))
            .addComponent(VelocityComponent.class, velocity)
            .addComponent(ProjectileComponent.class,
                new ProjectileComponent(shooter, dir, knockback, hit, pierce, splash, sticks))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.PROJECTILE, look, scale));
        if (gravity != 0) e.addComponent(GravityComponent.class, new GravityComponent(gravity));
        return e;
    }
}
