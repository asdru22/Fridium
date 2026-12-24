package io.github.asdru22.fridium.random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoiseTest {
    @Test
    void theSeedDecidesTheNoise() {
        assertEquals(new Noise(1).at(3.3, 4.7, 3), new Noise(1).at(3.3, 4.7, 3));
        assertNotEquals(new Noise(1).at(3.3, 4.7, 3), new Noise(2).at(3.3, 4.7, 3));
    }

    @Test
    void itStaysInRangeUsesItAndIsSmooth() {
        var noise = new Noise(5);
        double least = 0, most = 0;
        for (int x = -300; x < 300; x++)
            for (int y = -300; y < 300; y++) {
                double at = noise.at(x / 10.0, y / 10.0, 2);
                least = Math.min(least, at);
                most = Math.max(most, at);
                assertEquals(at, noise.at(x / 10.0 + 0.001, y / 10.0, 2), 0.02, "smooth at " + x + ", " + y);
            }
        assertTrue(least >= -1 && least < -0.5, "least " + least);
        assertTrue(most <= 1 && most > 0.5, "most " + most);
    }
}
