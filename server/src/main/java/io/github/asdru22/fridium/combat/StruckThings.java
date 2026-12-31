package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.StruckComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: attacks that hit an area all at once strike their owner's own {@link StruckComponent}s in it, and the
 * blocks of the level, next to the foes. Projectiles do so one at a time, in {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}.
 */
public final class StruckThings {
    private StruckThings() {
    }

    /**
     * An attack of {@code attacker} strikes each of its things and each block that stands in {@code area}.
     */
    public static void strike(World world, HitResolver hits, Entity attacker, StruckArea area) {
        world.eachEntity(StruckComponent.class, TransformComponent.class, (e, thing, t) -> {
            if (thing.by(attacker) && area.reaches(t.pos, HitboxComponent.of(e))) thing.struck = true;
        });
        hits.strikeBlocks(world, attacker, area);
    }
}
