package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.net.Protocol.CastResult;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Client side: the HUD's wording of a {@link CastResult}, such as "Dash Cast" or "Not enough mana". The server sends
 * only the ability's or artefact's id and the outcome, so all of this text lives on the client.
 */
final class CastResultText {
    /**
     * One entry per {@link CastResult.Outcome}, given the name of what was cast: a missing one fails when the class
     * loads.
     */
    private static final Map<CastResult.Outcome, Function<String, String>> TEXT = text();

    private CastResultText() {
    }

    private static Map<CastResult.Outcome, Function<String, String>> text() {
        var m = new EnumMap<CastResult.Outcome, Function<String, String>>(CastResult.Outcome.class);
        m.put(CastResult.Outcome.CAST, name -> name + " Cast");
        m.put(CastResult.Outcome.NO_MANA, name -> "Not enough mana");
        m.put(CastResult.Outcome.ON_COOLDOWN, name -> name + " is not ready");
        m.put(CastResult.Outcome.NO_TARGET, name -> Text.get(Txt.HUD_NO_TARGET));
        m.put(CastResult.Outcome.TOO_CLOSE, name -> Text.get(Txt.HUD_TOO_CLOSE));
        for (var o : CastResult.Outcome.values())
            if (!m.containsKey(o)) throw new IllegalStateException("no text for cast outcome " + o);
        return m;
    }

    /**
     * @throws IllegalArgumentException for an unknown ability or item id
     */
    static String of(CastResult r) {
        var name = r.artefact ? Text.item(Items.get(r.ability)) : Text.ability(Abilities.get(r.ability));
        return TEXT.get(r.outcome).apply(name);
    }
}
