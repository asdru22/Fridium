package io.github.asdru22.fridium.combat.spawn;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.WeaponAttack;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * A projectile a weapon shoots, settled as the attack starts, so it can be shot again on the very same path.
 *
 * @param dir   the aim, a unit vector on the f and g axes
 * @param attack what it deals, null for nothing
 */
public record WeaponShot(ProjectileDef projectile, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir, float knockback,
                         WeaponAttack attack) {
    /**
     * Spawns it. Not while entities are iterated.
     *
     * @return its projectile
     */
    public Entity fly(World world) {
        var arrow = ProjectileSpawner.spawn(world, projectile, shooter, new Vector3(start), new Vector3(vel), new Vector2(dir),
            knockback, null);
        arrow.getComponent(ProjectileComponent.class).orElseThrow().attack = attack;
        return arrow;
    }

    /**
     * Spawns it as one of an attack made again: its frames count for itself, or those the first grants would keep it off
     * the same target.
     */
    public void flyAgain(World world) {
        var arrow = fly(world);
        arrow.getComponent(ProjectileComponent.class).orElseThrow().source = arrow;
    }
}
