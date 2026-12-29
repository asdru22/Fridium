package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: this projectile flies faster along its way for the rest of its flight, boosted by an ally's wire
 * ({@link io.github.asdru22.fridium.combat.upgrades.Accelerator}): read it through
 * {@link io.github.asdru22.fridium.combat.Pace}. One that has it is not boosted again.
 *
 * @param pace times its usual speed it flies at, above 1
 */
public record HastenedComponent(float pace) implements Component {
    public HastenedComponent {
        if (!(pace > 1)) throw new IllegalArgumentException("pace must be above 1");
    }
}
