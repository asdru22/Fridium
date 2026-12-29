package io.github.asdru22.fridium.ui;

import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.Map;

/**
 * How the player reads a running effect, in the HUD and in the character window.
 */
public final class EffectText {
    private EffectText() {
    }

    /**
     * Its name with the seconds it has left, rounded up, as {@code timed} puts them together; the name alone for one that
     * is {@link EffectDef#renewed}.
     */
    public static String named(EffectDef effect, float secondsLeft, Txt timed) {
        if (effect.renewed()) return Text.effect(effect);
        return Text.get(timed, Text.effect(effect), Integer.toString((int) Math.ceil(secondsLeft)));
    }

    /**
     * What it does. Its text may name how strong it is, as {@code {power}}, for one whose power is an amount.
     */
    public static String description(EffectDef effect, float power) {
        return Descriptions.fill(Description.key("effect", effect.id()), Text.effectDescription(effect),
            Map.of("power", (double) power));
    }
}
