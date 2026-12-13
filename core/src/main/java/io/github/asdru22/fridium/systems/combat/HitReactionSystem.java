package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Counts down invulnerability frames and slides knocked-back entities.
 */
public final class HitReactionSystem implements GameSystem {
    private final Level level;

    public HitReactionSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.each(InvulnerableComponent.class, i -> i.tick(delta));
        world.each(KnockbackComponent.class, TransformComponent.class, (k, t) -> k.step(t.pos, delta, level));
    }
}
