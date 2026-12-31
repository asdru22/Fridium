package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: links every living mob with a {@link SpearWallComponent} to the others whose body is within its range.
 * Add it once everything moved, before heroes' hits land.
 */
public final class SpearWallSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        world.eachEntity(SpearWallComponent.class, TransformComponent.class, (mob, wall, at) -> {
            wall.linked.clear();
            if (mob.hasComponent(DyingComponent.class)) return;
            world.eachEntity(SpearWallComponent.class, TransformComponent.class, (other, w, t) -> {
                if (other != mob && !other.hasComponent(DyingComponent.class)
                    && HitboxComponent.of(other).gap(HitboxComponent.middle(mob, at.pos), t.pos).length() <= wall.range)
                    wall.linked.add(other);
            });
        });
    }
}
