package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Client side, on the own hero: what the server made of its attack clicks, as the newest snapshot says, for
 * {@link io.github.asdru22.fridium.combat.AttackMirror#answer}.
 */
public final class AttackAnswerComponent implements Component {
    /**
     * The last {@link Protocol.Input#seq} the server applied, and that of the click its latest attack started with.
     */
    public int applied, started;
    /**
     * Seconds that attack makes the next one wait in all.
     */
    public float wait;
}
