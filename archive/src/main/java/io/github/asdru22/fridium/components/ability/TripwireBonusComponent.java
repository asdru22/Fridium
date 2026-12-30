package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * What skills add to the wires of a hero. In the game these were the stats {@code TRIPWIRE_LENGTH},
 * {@code TRIPWIRE_SECONDS} and {@code TRIPWIRE_POWER}, given by Long Wire, Lasting Charge and High Voltage.
 *
 * @param length  tiles added to the longest a wire can be
 * @param seconds seconds added to the time it stays
 * @param power   times what it deals
 */
public record TripwireBonusComponent(float length, float seconds, double power) implements Component {
    public static final TripwireBonusComponent NONE = new TripwireBonusComponent(0, 0, 1);

    /**
     * That of {@code hero}; {@link #NONE} for one without.
     */
    public static TripwireBonusComponent of(Entity hero) {
        return hero.getComponent(TripwireBonusComponent.class).orElse(NONE);
    }
}
