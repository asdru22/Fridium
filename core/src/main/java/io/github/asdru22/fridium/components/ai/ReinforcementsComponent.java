package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.combat.Reinforcements;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Server side: lets a mob call others ({@link CalledComponent}), and how far it is with a call.
 * {@link io.github.asdru22.fridium.systems.ai.ReinforcementSystem} drives it.
 */
public final class ReinforcementsComponent implements ControlComponent {
    public final Reinforcements call;
    /**
     * Seconds until the next call may start.
     */
    public float cooldown;
    /**
     * Seconds of the call left; 0 while it does not call.
     */
    public float callLeft;

    public ReinforcementsComponent(Reinforcements call) {
        this.call = call;
        cooldown = call.first();
    }
}
