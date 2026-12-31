package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.AggressorComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Counts down invulnerability frames and counts up the time since foes hurt someone, slides knocked-back entities and refills the health of unkillable ones left
 * alone long enough.
 */
public final class HitReactionSystem implements GameSystem {
    private final Level level;

    public HitReactionSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.each(InvulnerableComponent.class, i -> i.tick(delta));
        world.each(AggressorComponent.class, a -> a.ago += delta);
        world.each(UnkillableComponent.class, HealthComponent.class, (u, h) -> {
            u.idle += delta;
            if (u.idle >= u.seconds) h.set(h.max());
        });
        world.eachEntity(KnockbackComponent.class, TransformComponent.class,
            (e, k, t) -> k.step(t.pos, HitboxComponent.of(e), delta, level));
    }
}
