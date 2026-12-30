package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.effects.TieShots;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.List;

/**
 * The two effects as {@link Effects} held them, but not registered. Their icon and sound are in {@code archive/assets}.
 */
public final class TripwireEffects {
    private static final SpriteRef ICON = new SpriteRef("effects/tripwire");
    private static final SoundRef SOUND = new SoundRef("ability/tripwire", List.of("ability/tripwire"));

    /**
     * Cast Tripwire ({@link TripwireAbility}): the next two shots get a wire between them, and the second ends it. Changes
     * no stat.
     */
    public static final EffectDef TRIPWIRE = of("tripwire",
        new TieShots(TripwireAbility.SHOTS, () -> TripwireEffects.TRIPWIRE));
    /**
     * Cast Electric Field, the Trapper's Tripwire: the next three shots close a triangle, and the third ends it. Changes
     * no stat.
     */
    public static final EffectDef ELECTRIC_FIELD = of("electric_field",
        new TieShots(TripwireAbility.FIELD_SHOTS, () -> TripwireEffects.ELECTRIC_FIELD));

    private TripwireEffects() {
    }

    private static EffectDef of(String id, TieShots rule) {
        return new EffectDef(id, ICON, List.of(), List.of(rule), false, SOUND, false, false);
    }
}
