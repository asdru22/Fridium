package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;

import java.util.Map;

/**
 * Client side: the colours of the sparks that rise from whoever has an effect, for the effects that show on the body and
 * not only as an icon.
 */
public final class EffectSparks {
    private static final Map<EffectDef, Color[]> COLORS = Map.of(Effects.BURNING, FireballLook.EMBERS);

    private EffectSparks() {
    }

    /**
     * The colours of {@code effect}'s sparks, or null for one that throws none.
     */
    public static Color[] of(EffectDef effect) {
        return COLORS.get(effect);
    }
}
