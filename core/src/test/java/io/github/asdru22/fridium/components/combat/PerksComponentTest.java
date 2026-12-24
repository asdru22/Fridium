package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.Thorns;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PerksComponentTest {
    private static final Perk WORN = new HealOnHit(1), OTHER = new HealOnHit(2), GUARD = new Thorns(3);

    private final PerksComponent perks = new PerksComponent(List.of(WORN));

    @Test
    void newGearReplacesWornPerksAndKeepsTemporaryOnes() {
        perks.add("guard", GUARD);
        perks.wear(List.of(OTHER));
        assertEquals(List.of(OTHER, GUARD), perks.all());
        perks.wear(List.of());
        assertEquals(List.of(GUARD), perks.all());
    }

    @Test
    void aKeyTakesAwayOnlyItsOwn() {
        perks.add("guard", GUARD);
        perks.add("dome", OTHER);
        perks.remove("guard");
        perks.remove("never added");
        assertEquals(List.of(WORN, OTHER), perks.all());
    }

    @Test
    void addingAgainUnderAKeyDoesNotStack() {
        perks.add("guard", GUARD);
        perks.add("guard", GUARD);
        assertEquals(List.of(WORN, GUARD), perks.all());
    }
}
