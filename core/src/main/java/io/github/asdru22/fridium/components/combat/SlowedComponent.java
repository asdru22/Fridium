package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: time passes slower for this mob or projectile: read it through
 * {@link io.github.asdru22.fridium.combat.Pace}. A mob has it for as long as an effect with the rule
 * {@link io.github.asdru22.fridium.combat.effects.SlowTime}, a projectile while it flies through a
 * {@link SlowFieldComponent}.
 *
 * @param pace share of its usual speed it does things at, above 0 and below 1
 */
public record SlowedComponent(float pace) implements Component {
    public SlowedComponent {
        if (!(pace > 0 && pace < 1)) throw new IllegalArgumentException("pace must be between 0 and 1");
    }
}
