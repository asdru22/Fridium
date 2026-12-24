package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.net.Protocol.CastResult;
import io.github.asdru22.fridium.text.TestText;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CastResultTextTest {
    @Test
    void everyOutcomeHasText() {
        TestText.load();
        for (var outcome : CastResult.Outcome.values()) {
            var result = new CastResult();
            result.ability = Abilities.DASH.id();
            result.outcome = outcome;
            assertFalse(CastResultText.of(result).isBlank(), outcome.name());
        }
    }
}
