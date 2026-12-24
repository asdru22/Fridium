package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AbilitiesComponentTest {
    private interface LeapUpgrade extends AbilityUpgrade {
    }

    private interface DomeUpgrade extends AbilityUpgrade {
    }

    private record Farther(int tiles) implements LeapUpgrade {
    }

    private record Wider() implements DomeUpgrade {
    }

    @Test
    void anAbilityGetsOnlyTheUpgradesOfItsKindInOrder() {
        var abilities = new AbilitiesComponent().upgrade(new Farther(2)).upgrade(new Wider()).upgrade(new Farther(1));
        assertEquals(List.of(new Farther(2), new Farther(1)), abilities.upgrades(LeapUpgrade.class));
        assertEquals(List.of(new Wider()), abilities.upgrades(DomeUpgrade.class));
        assertEquals(List.of(), new AbilitiesComponent().upgrades(LeapUpgrade.class));
    }
}
