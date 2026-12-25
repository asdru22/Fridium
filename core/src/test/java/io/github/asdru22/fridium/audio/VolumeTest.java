package io.github.asdru22.fridium.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VolumeTest {
    @Test
    void stopsAtBothEnds() {
        assertEquals(new Volume(100), new Volume(95).louder(1));
        assertEquals(new Volume(0), new Volume(5).louder(-1));
        assertEquals(new Volume(40), new Volume(50).louder(-1));
        assertEquals(new Volume(100), new Volume(900), "a settings file edited by hand");
    }

    @Test
    void clicksGoRoundEveryStep() {
        var volume = new Volume(60);
        for (int i = 0; i < 11; i++) volume = volume.next();
        assertEquals(new Volume(60), volume);
    }

    @Test
    void gainRunsFromSilentToFull() {
        assertEquals(0, new Volume(0).gain());
        assertEquals(1, new Volume(100).gain());
        for (int p = 10; p <= 100; p += 10) assertTrue(new Volume(p).gain() > new Volume(p - 10).gain());
    }
}
