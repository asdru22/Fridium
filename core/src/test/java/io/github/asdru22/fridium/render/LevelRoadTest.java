package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.progression.LevelRewards.Reward;
import io.github.asdru22.fridium.render.LevelRoad.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelRoadTest {
    private final LevelRoad road = new LevelRoad(5, 0.5f);

    @Test
    void onlyTheLevelAfterTheHerosIsNext() {
        assertEquals(State.REACHED, road.state(0));
        assertEquals(State.REACHED, road.state(5));
        assertEquals(State.NEXT, road.state(6));
        assertEquals(State.AHEAD, road.state(7));
    }

    @Test
    void theLineAfterTheHerosLevelFillsWithItsXp() {
        assertEquals(1, road.walked(4));
        assertEquals(0.5f, road.walked(5));
        assertEquals(0, road.walked(6));
    }

    @Test
    void theRoadIsLookedAtFromTheNextLevelOrTheLast() {
        assertEquals(1, new LevelRoad(0, 0).focus());
        assertEquals(6, road.focus());
        assertEquals(LevelCurve.MAX_LEVEL, new LevelRoad(LevelCurve.MAX_LEVEL, 1).focus());
    }

    @Test
    void aLevelLooksLikeWhatItGives() {
        assertEquals(LevelNode.START, LevelNode.of(0));
        assertEquals(LevelNode.LEVEL, LevelNode.of(1));
        for (var reward : Reward.values()) assertEquals(LevelNode.MILESTONE, LevelNode.of(reward.level));
    }

    @Test
    void theStartIsSquareAndTheOthersRound() {
        assertEquals(17, LevelNode.START.width(0, 17));
        for (var node : new LevelNode[]{LevelNode.LEVEL, LevelNode.MILESTONE}) {
            int size = node.size;
            assertEquals(size, node.width(size / 2, size));
            for (int row = 0; row < size; row++) {
                assertEquals(1, node.width(row, size) % 2);
                assertEquals(node.width(row, size), node.width(size - 1 - row, size));
            }
            assertTrue(node.width(0, size) < size / 2);
        }
    }
}
