package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.Consumer;

/**
 * Server side: tells {@code killed} the marker of every mob that is dying, each tick until the mob is gone, so it must
 * take the same marker again. Add it after {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, which marks the
 * mob dying: the kill is then known in the tick its loot and XP are given, so a save never has one without the other.
 */
public final class MobClearSystem implements GameSystem {
    private final Consumer<Placed> killed;

    public MobClearSystem(Consumer<Placed> killed) {
        this.killed = killed;
    }

    @Override
    public void update(World world, float delta) {
        world.each(PlacedComponent.class, DyingComponent.class, (from, dying) -> killed.accept(from.as()));
    }
}
