package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;
import io.github.asdru22.fridium.content.level.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArrivalsTest {
    /**
     * A hero spawn at (0, 0) and a door at (2, 0).
     */
    private static final Level LEVEL = Level.parse("P.D");

    @Test
    void comingThroughADoorArrivesOnADoor() {
        assertEquals(new Vector2(2, 0), LEVEL.arrivals().first());
    }

    @Test
    void comingInOtherwiseArrivesAtTheHeroSpawns() {
        assertEquals(LEVEL.heroSpawns(), LEVEL.spawns());
    }

    @Test
    void aLevelNeedsNoHeroSpawn() {
        assertEquals(new Vector2(2, 0), Level.parse("..D").spawns().first(), "its doors stand in");
        assertEquals(new Vector2(1, 0), Level.parse("#..").spawns().first(), "else its first floor tile");
        assertEquals(new Vector2(1, 0), Level.parse("#..").arrivals().first());
    }
}
