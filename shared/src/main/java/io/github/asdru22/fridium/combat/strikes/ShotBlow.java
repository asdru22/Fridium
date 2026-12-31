package io.github.asdru22.fridium.combat.strikes;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.StrikeBlow;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Shoots {@code projectile} at where the target is now, at {@code speed} tiles per second, so it can be sidestepped. It
 * lands with the striker's own attack. Meant for a projectile without gravity: one with gravity drops short.
 */
public record ShotBlow(ProjectileDef projectile, float speed) implements StrikeBlow {
    /**
     * Along the very line it flies, as it goes for the middle of the foe alone.
     */
    @Override
    public boolean open(HitResolver hits, Entity striker, Vector3 at, Entity foe, Vector3 feet) {
        float tiles = Vector2.dst(at.x, at.y, feet.x, feet.y);
        var over = new Vector3(at.x, at.y, at.z + Launch.HEIGHT);
        var way = HitboxComponent.middle(foe, feet).sub(over);
        // It starts beyond the foe, or right below or above it.
        if (tiles <= Launch.AHEAD) return hits.open(over, way.add(over));
        var start = Launch.start(at, new Vector2(way.x, way.y).nor());
        return hits.open(start, way.scl(1 - Launch.AHEAD / tiles).add(start));
    }

    @Override
    public boolean landsAtOnce() {
        return false;
    }

    @Override
    public void deliver(Delivery d) {
        var from = d.striker().getComponent(TransformComponent.class).orElse(null);
        var to = d.target().getComponent(TransformComponent.class).orElse(null);
        if (from == null || to == null) return;
        Vector2 dir = d.direction();
        // Measured from over the striker's feet, as the foe may stand nearer than the shot starts.
        var vel = Launch.straightAt(new Vector3(from.pos).add(0, 0, Launch.HEIGHT), HitboxComponent.middle(d.target(), to.pos),
            speed);
        if (vel.isZero()) return;
        ProjectileSpawner.spawn(d.world(), projectile, d.striker(), Launch.start(from.pos, dir), vel, dir,
            d.knockback(), null);
    }
}
