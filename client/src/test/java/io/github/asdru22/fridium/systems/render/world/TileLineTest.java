package io.github.asdru22.fridium.systems.render.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TileLineTest {
    private static List<List<Integer>> tiles(List<TileLine> line) {
        return line.stream().map(p -> List.of(p.tileF(), p.tileG())).toList();
    }

    @Test
    void aLineWithinATileIsOnePiece() {
        assertEquals(List.of(new TileLine(2, 3, 1.75f, 3, 2.25f, 3.25f)), TileLine.split(1.75f, 3, 2.25f, 3.25f));
    }

    @Test
    void itIsCutWhereItCrossesATileEdgeEitherWay() {
        assertEquals(List.of(List.of(1, 1), List.of(2, 1), List.of(3, 1)), tiles(TileLine.split(1, 1, 3, 1)));
        assertEquals(List.of(List.of(3, 1), List.of(2, 1), List.of(1, 1)), tiles(TileLine.split(3, 1, 1, 1)));
        assertEquals(1.5f, TileLine.split(1, 1, 3, 1).getFirst().f1(), 1e-6f);
    }

    @Test
    void itsPiecesFollowEachOtherWithoutGaps() {
        var line = TileLine.split(0.3f, 2.9f, 2.1f, 1.2f);
        assertEquals(0.3f, line.getFirst().f0(), 1e-6f);
        assertEquals(1.2f, line.getLast().g1(), 1e-6f);
        for (int i = 1; i < line.size(); i++) {
            assertEquals(line.get(i - 1).f1(), line.get(i).f0(), 1e-6f);
            assertEquals(line.get(i - 1).g1(), line.get(i).g0(), 1e-6f);
        }
    }

    @Test
    void throughACornerItTouchesOnlyTheTwoTilesItCrosses() {
        assertEquals(List.of(List.of(1, 1), List.of(2, 2)), tiles(TileLine.split(1, 1, 2, 2)));
    }

    @Test
    void aLineWithoutLengthIsNothing() {
        assertTrue(TileLine.split(1, 1, 1, 1).isEmpty());
    }
}
