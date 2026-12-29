package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Something a skill adds to the totems its hero's abilities plant ({@link TotemAbility}); those of artefacts get none.
 * A totem keeps the upgrades its owner had when it was planted. Server side.
 */
public interface TotemUpgrade extends AbilityUpgrade {
    /**
     * {@code totem} was just planted, complete with its health and team.
     */
    default void planted(Entity totem) {
    }

    /**
     * The totem acted, as its {@link TotemAction} does each period. Called outside world iteration.
     */
    default void act(TotemAction.Pulse pulse) {
    }

    /**
     * How much the totem heals {@code ally} for, about to be {@code amount}.
     */
    default double healing(Entity ally, double amount) {
        return amount;
    }

    /**
     * The totem's healing would have given {@code ally} {@code over} more health than it has room for. Not called for
     * one that cannot be healed, such as another totem.
     */
    default void overhealed(Entity ally, double over) {
    }
}
