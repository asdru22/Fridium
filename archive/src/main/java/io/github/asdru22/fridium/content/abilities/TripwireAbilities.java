package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.content.effects.TripwireEffects;

/**
 * The two abilities as {@code Abilities} held them. They are not registered: no saved or sent id finds them.
 */
public final class TripwireAbilities {
    public static final Ability TRIPWIRE = new TripwireAbility("tripwire", TripwireEffects.TRIPWIRE,
        TripwireAbility.SHOTS);
    /**
     * The Trapper's Tripwire.
     */
    public static final Ability ELECTRIC_FIELD = new TripwireAbility("electric_field", TripwireEffects.ELECTRIC_FIELD,
        TripwireAbility.FIELD_SHOTS);

    private TripwireAbilities() {
    }
}
