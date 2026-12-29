package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Foes' AI and totems do not see this entity: {@link io.github.asdru22.fridium.ai.Targeting} leaves it out, except for
 * a mob angry with it. Server side, given and taken by the {@link io.github.asdru22.fridium.combat.effects.Hide} rule
 * of an effect; on a replica, mirrored by {@code HiddenField}, so it is drawn faint.
 */
public final class HiddenComponent implements Component {
    /**
     * Server side: whether it dodged a hit since the {@code Hide} rule last looked, which shakes off the mobs angry with it
     * but not those it taunted: they are kept from its allies on purpose.
     */
    public boolean dodged;
}
