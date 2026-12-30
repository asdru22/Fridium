package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WirePathTest {
    private static final float FLOOR = Level.FLOOR_H, FAR = 20;

    /**
     * The wire in {@code row}, one row of tiles, between two points that high over the floor.
     */
    private static Optional<WirePath> wire(String row, float from, float to, float over, float longest) {
        return wire(Level.parse(row), from, to, over, longest);
    }

    private static Optional<WirePath> wire(Level level, float from, float to, float over, float longest) {
        return WirePath.of(level, new Vector3(from, 0, FLOOR + over), new Vector3(to, 0, FLOOR + over), longest);
    }

    /**
     * One row of ten tiles of grass, with walls on {@code walls}, whose tops nobody can stand on.
     */
    private static Level walls(Integer... walls) {
        var level = Level.builder(10, 1);
        for (int f = 0; f < 10; f++)
            level.column(f, 0, List.of(walls).contains(f) ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER) : Blocks.stack(Blocks.GRASS));
        return level.build();
    }

    private static void runs(float from, float to, Optional<WirePath> wire) {
        assertEquals(from, wire.orElseThrow().from().x, 0.11f);
        assertEquals(to, wire.orElseThrow().to().x, 0.11f);
    }

    @Test
    void runsOnTheGroundBelowBothEnds() {
        var wire = wire("P.........", 1, 6, 0.8f, FAR);
        runs(1, 6, wire);
        assertEquals(FLOOR, wire.orElseThrow().from().z);
        assertEquals(FLOOR, wire.orElseThrow().to().z);
    }

    @Test
    void stopsShortAtItsLongestLength() {
        var wire = wire("P.........", 1, 9, 0, 6).orElseThrow();
        assertEquals(6, wire.from().dst(wire.to()), 1e-4f);
        assertEquals(1, wire.from().x, 1e-4f, "the first shot holds");
        assertEquals(6, wire("P.........", 9, 1, 0, 6).map(w -> w.from().dst(w.to())).orElseThrow(), 1e-4f);
    }

    @Test
    void stopsAtAWallAndABlockButClimbsAStep() {
        runs(1, 4.5f, wire("P....#....", 1, 9, 0, FAR));
        runs(1, 4.5f, wire("P....1....", 1, 9, 0, FAR));
        runs(1, 9, wire("P....a....", 1, 9, 0, FAR));
        runs(9, 5.5f, wire("P....#....", 9, 1, 0, FAR));
    }

    @Test
    void anEndNobodyCouldStandAtComesBackToWhereOneCan() {
        // On top of the walls, as an arrow that flew high lands there.
        runs(2.5f, 7.5f, wire(walls(2, 8), 2, 8, 1, FAR));
        runs(1, 9.5f, wire("P.........", 1, 14, 0, FAR));
        runs(9.5f, 1, wire("P.........", 14, 1, 0, FAR));
    }

    @Test
    void thereIsNoneWithoutRoom() {
        assertTrue(wire("P.........", 3, 3, 0, FAR).isEmpty(), "both in one spot");
        assertTrue(wire(walls(2, 3, 4), 3, 4, 1, FAR).isEmpty(), "both on walls");
        assertTrue(wire("P.........", 12, 15, 0, FAR).isEmpty(), "both outside the map");
    }
}
