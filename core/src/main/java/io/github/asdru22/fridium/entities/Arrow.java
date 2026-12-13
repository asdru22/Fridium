package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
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
    /**
     * A plain arrow: stops at the first target, no splash.
     */
    public static final Projectile TYPE = new Projectile("arrow", 1, GRAVITY, 0, 0, true);

    private Arrow() {
    }

    /**
     * Spawns a plain {@link #TYPE} arrow; see {@link Projectile#spawn}.
     */
    public static Entity spawn(World world, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir, float knockback,
                               Hit hit) {
        return TYPE.spawn(world, shooter, start, vel, dir, knockback, hit);
    }
}
