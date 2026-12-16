package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArrivalsTest {
    /**
     * A hero spawn at (0, 0) and a door back to {@link Level#PARSED_DOOR} at (2, 0).
     */
    private static final Level LEVEL = Level.parse("P.D");

    @Test
    void comingThroughADoorArrivesOnTheDoorLeadingBack() {
        var arrivals = LEVEL.arrivals(Level.PARSED_DOOR);
        assertEquals(1, arrivals.size);
        assertEquals(new Vector2(2, 0), arrivals.first());
    }

    @Test
    void withNoDoorBackOrNoOriginArrivesAtTheHeroSpawns() {
        assertEquals(LEVEL.heroSpawns(), LEVEL.arrivals("somewhere_else"));
        assertEquals(LEVEL.heroSpawns(), LEVEL.arrivals(null));
    }
}
