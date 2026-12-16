package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.abilities.Abilities;
import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.net.Protocol.CastResult;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Client side: the HUD's wording of a {@link CastResult}, such as "Dash Cast" or "Not enough mana". The server sends
 * only the ability's id and the outcome, so all of this text lives on the client.
 */
final class CastResultText {
    /**
     * One entry per {@link CastResult.Outcome}: a missing one fails when the class loads.
     */
    private static final Map<CastResult.Outcome, Function<Ability, String>> TEXT = text();

    private CastResultText() {
    }

    private static Map<CastResult.Outcome, Function<Ability, String>> text() {
        var m = new EnumMap<CastResult.Outcome, Function<Ability, String>>(CastResult.Outcome.class);
        m.put(CastResult.Outcome.CAST, a -> a.name() + " Cast");
        m.put(CastResult.Outcome.NO_MANA, a -> "Not enough mana");
        for (var o : CastResult.Outcome.values())
            if (!m.containsKey(o)) throw new IllegalStateException("no text for cast outcome " + o);
        return m;
    }

    /**
     * @throws IllegalArgumentException for an unknown ability id
     */
    static String of(CastResult r) {
        return TEXT.get(r.outcome).apply(Abilities.get(r.ability));
    }
}
