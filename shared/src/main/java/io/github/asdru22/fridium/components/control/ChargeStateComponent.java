package io.github.asdru22.fridium.components.control;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the Light Beam this hero charges, as the server last said ({@code net.sync.ChargeField}). While the own
 * hero has it, a click shoots the charge and is no attack.
 */
public final class ChargeStateComponent implements Component {
    /**
     * How full it is: over 0, 1 when full, up to 2 for one charged as far beyond as it goes.
     */
    public float fill;
}
