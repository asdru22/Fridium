package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: links every living mob with a {@link SpearWallComponent} to the others within its range on the floor.
 * Add it once everything moved, before heroes' hits land.
 */
public final class SpearWallSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(SpearWallComponent.class, TransformComponent.class, (mob, wall, at) -> {
            wall.linked.clear();
            if (mob.hasComponent(DyingComponent.class)) return;
            world.eachEntity(SpearWallComponent.class, TransformComponent.class, (other, w, t) -> {
                if (other != mob && !other.hasComponent(DyingComponent.class) && near(at, t, wall.range))
                    wall.linked.add(other);
            });
        });
    }

    private static boolean near(TransformComponent a, TransformComponent b, float range) {
        float f = a.pos.x - b.pos.x, g = a.pos.y - b.pos.y;
        return f * f + g * g <= range * range;
    }
}
