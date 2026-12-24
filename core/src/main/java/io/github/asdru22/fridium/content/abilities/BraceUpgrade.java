package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Something a skill adds to Brace, whatever version of it the hero casts. The effect it gives runs the hooks
 * ({@link io.github.asdru22.fridium.combat.effects.RunBraceUpgrades}). Server side.
 */
public interface BraceUpgrade extends AbilityUpgrade {
    /**
     * {@code self} is braced. Called every tick while it lasts, outside {@link World} iteration.
     */
    default void tick(World world, Entity self, float delta) {
    }
}
