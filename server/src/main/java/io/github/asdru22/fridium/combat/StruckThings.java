package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.StruckComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.Predicate;

/**
 * Server side: attacks that hit an area all at once strike their owner's own {@link StruckComponent}s in it, next to the
 * foes. Projectiles do so one at a time, in {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}.
 */
public final class StruckThings {
    private StruckThings() {
    }

    /**
     * An attack of {@code attacker} strikes each of its things that stands where {@code reached} says.
     */
    public static void strike(World world, Entity attacker, Predicate<Vector3> reached) {
        world.eachEntity(StruckComponent.class, TransformComponent.class, (e, thing, t) -> {
            if (thing.by(attacker) && reached.test(t.pos)) thing.struck = true;
        });
    }
}
