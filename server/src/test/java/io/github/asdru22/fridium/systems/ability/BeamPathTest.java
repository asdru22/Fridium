package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeamPathTest {
    private static final int SIZE = 20, BLOCK = 8;
    private static final float H = Level.FLOOR_H + 0.6f;
    private static final Vector3 FROM = new Vector3(2, 5, H);
    private static final Vector2 ALONG = new Vector2(1, 0);

    /**
     * Open grass, but for a line of {@code column} at f = {@link #BLOCK}.
     */
    private static Level level(BlockDef... column) {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++) level.column(f, g, f == BLOCK ? Blocks.stack(column) : Blocks.stack(Blocks.GRASS));
        return level.build();
    }

    private static Vector3 end(Level level, float slope, float range) {
        return BeamPath.of(level, FROM, ALONG, slope, range).to();
    }

    @Test
    void reachesItsRangeOverOpenFloor() {
        var end = end(level(Blocks.GRASS), 0, 10);
        assertEquals(12, end.x, 1e-3f);
        assertEquals(5, end.y, 1e-3f);
        assertEquals(H, end.z, 1e-3f);
    }

    @Test
    void stopsAtTheSideOfABlockAndTheEndOfTheMap() {
        assertEquals(BLOCK - 0.5f, end(level(Blocks.GRASS, Blocks.DIRT), 0, 10).x, 0.06f);
        assertEquals(BLOCK - 0.5f, end(level(Blocks.GRASS, Blocks.WALL), 0, 10).x, 0.06f);
        assertEquals(SIZE - 0.5f, end(level(Blocks.GRASS), 0, 100).x, 0.06f);
    }

    @Test
    void goesOverABlockItIsAimedHigherThan() {
        assertEquals(12, end(level(Blocks.GRASS, Blocks.DIRT), 0.2f, 10).x, 1e-3f);
    }

    @Test
    void endsWhereItMeetsTheFloor() {
        assertEquals(2 + 0.6f / 0.1f, end(level(Blocks.GRASS), -0.1f, 10).x, 0.06f);
    }

    @Test
    void touchesWhoStandsInItAndNobodyBehindItsEnd() {
        var path = BeamPath.of(level(Blocks.GRASS), FROM, ALONG, 0, 10);
        assertTrue(path.touches(new Vector3(6, 5.3f, Level.FLOOR_H), Hitbox.ACTOR));
        assertFalse(path.touches(new Vector3(6, 5.4f, Level.FLOOR_H), Hitbox.ACTOR));
        assertTrue(path.touches(new Vector3(12.3f, 5, Level.FLOOR_H), Hitbox.ACTOR));
        assertFalse(path.touches(new Vector3(12.4f, 5, Level.FLOOR_H), Hitbox.ACTOR));
        assertFalse(path.touches(new Vector3(1.6f, 5, Level.FLOOR_H), Hitbox.ACTOR));
        assertFalse(path.touches(new Vector3(6, 5, Level.FLOOR_H + 3), Hitbox.ACTOR), "high above it");
    }

    /**
     * As such a block is not in the beam, but where that ends.
     */
    @Test
    void strikesTheBlockThatStopsItAndNoneBeside() {
        var path = BeamPath.of(level(Blocks.GRASS, Blocks.DIRT), FROM, ALONG, 0, 10);
        var block = new Hitbox(0.5f, 1);
        assertNotNull(path.into());
        var hit = new Vector3(Math.round(path.into().x), 5, Level.FLOOR_H);
        assertTrue(path.struck().reaches(hit, block));
        assertFalse(path.struck().reaches(new Vector3(hit).add(0, 1.6f, 0), block));
        assertFalse(path.struck().reaches(new Vector3(hit).add(0, 0, 1), block), "the one on top of it");
        assertNull(BeamPath.of(level(Blocks.GRASS), FROM, ALONG, 0, 10).into());
    }
}
