package io.github.asdru22.fridium.server;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartySizeTest {
    @Test
    void mobsUseTheirAbilitiesAgainstTwoOrMore() {
        assertFalse(PartySize.SOLO.mobAbilities());
        for (int players = 2; players <= Room.MAX_PLAYERS; players++)
            assertTrue(new PartySize(players).mobAbilities());
    }
}
