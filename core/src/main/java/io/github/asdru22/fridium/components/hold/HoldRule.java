package io.github.asdru22.fridium.components.hold;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.strings.Txt;

/**
 * What one kind of held thing asks of a hold beyond time and reach, which
 * {@link io.github.asdru22.fridium.systems.hold.HoldSystem} checks for all of them: one implementation per kind, held
 * on the thing's {@link io.github.asdru22.fridium.components.hold.HoldableComponent}.
 */
public interface HoldRule {
    /**
     * Whether {@code held} can be held at all now; when not, a hold on it is let go, and nobody is told.
     */
    default boolean holdable(Entity held) {
        return true;
    }

    /**
     * What this tick of {@code hero} holding {@code held} in {@code world} does.
     */
    Step step(World world, Entity hero, Entity held);

    /**
     * The text a player is told, once each time, when {@link #step} refuses its hold of {@code held}; only read then.
     */
    default Txt refusal(Entity held) {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " never refuses");
    }

    enum Step {
        /**
         * The tick counts towards the hold.
         */
        COUNT,
        /**
         * The hold goes back to 0 and counts again from the next tick on.
         */
        RESTART,
        /**
         * As {@link #RESTART}, and the player is told {@link #refusal} once until a tick counts again.
         */
        REFUSE
    }
}
