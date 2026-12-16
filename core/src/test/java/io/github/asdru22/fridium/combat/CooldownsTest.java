package io.github.asdru22.fridium.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CooldownsTest {
    private final Cooldowns cooldowns = new Cooldowns();

    @Test
    void anIdNeverStartedIsReady() {
        assertTrue(cooldowns.ready("dash"));
        assertEquals(0, cooldowns.left("dash"));
        assertEquals(0, cooldowns.fraction("dash"));
    }

    @Test
    void aStartedCooldownRunsDownToReady() {
        cooldowns.start("dash", 2);
        assertFalse(cooldowns.ready("dash"));
        assertEquals(1, cooldowns.fraction("dash"), 1e-6);

        cooldowns.tick(0.5f);
        assertEquals(1.5, cooldowns.left("dash"), 1e-6);
        assertEquals(2, cooldowns.total("dash"), 1e-6);
        assertEquals(0.75, cooldowns.fraction("dash"), 1e-6);

        cooldowns.tick(1.5f);
        assertTrue(cooldowns.ready("dash"));
        assertTrue(cooldowns.running().isEmpty(), "a finished cooldown is forgotten");
    }

    @Test
    void idsCountApart() {
        cooldowns.start(Cooldowns.artefact(1), 1);
        cooldowns.start(Cooldowns.artefact(2), 3);
        cooldowns.tick(1);
        assertTrue(cooldowns.ready(Cooldowns.artefact(1)));
        assertFalse(cooldowns.ready(Cooldowns.artefact(2)));
    }

    @Test
    void noSecondsLeavesItReady() {
        cooldowns.start("dash", 0);
        assertTrue(cooldowns.ready("dash"));
    }
}
