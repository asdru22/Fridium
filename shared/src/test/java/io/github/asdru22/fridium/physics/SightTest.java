package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Two people of normal size in a field 7 by 5, on the row g = 2, and what may be between them.
 */
class SightTest {
    private static final float FLOOR = 1;

    /**
     * The field, with {@code on} stacked on the grass at (3, 2).
     */
    private static Level field(BlockDef... on) {
        return field(3, 3, on);
    }

    /**
     * The field, with {@code on} stacked on the grass of all tiles of the row from {@code first} to {@code last}.
     */
    private static Level field(int first, int last, BlockDef... on) {
        var stack = new BlockDef[on.length + 1];
        stack[0] = Blocks.GRASS;
        System.arraycopy(on, 0, stack, 1, on.length);
        var b = Level.builder(7, 5);
        for (int f = 0; f < 7; f++) for (int g = 0; g < 5; g++)
            b.column(f, g, g == 2 && f >= first && f <= last ? Blocks.stack(stack) : Blocks.stack(Blocks.GRASS));
        return b.build();
    }

    /**
     * Whether a blow from the middle of someone at {@code from} gets to someone at {@code to}, and the other way round,
     * which must be the same.
     */
    private static boolean clear(Level level, Vector3 from, Vector3 to) {
        boolean there = Sight.clear(level, Hitbox.ACTOR.middle(from), to, Hitbox.ACTOR);
        assertEquals(there, Sight.clear(level, Hitbox.ACTOR.middle(to), from, Hitbox.ACTOR), "back from " + to);
        return there;
    }

    private static boolean clear(Level level, float from, float to) {
        return clear(level, new Vector3(from, 2, FLOOR), new Vector3(to, 2, FLOOR));
    }

    @Test
    void nothingIsInTheWayOnOpenGround() {
        assertTrue(clear(field(), 0, 6));
        assertTrue(clear(field(), 3, 3));
    }

    @Test
    void aFullBlockIsAndAHalfOneIsNot() {
        assertFalse(clear(field(Blocks.WALL), 2, 4));
        assertTrue(clear(field(Blocks.HALF_GRASS), 2, 4));
        assertFalse(clear(field(Blocks.GRASS, Blocks.HALF_GRASS), 2, 4), "one on a full one");
    }

    @Test
    void bothTouchingTheSameWall() {
        var level = field(Blocks.WALL);
        assertFalse(clear(level, 2.15f, 3.85f), "from both sides");
        assertTrue(clear(level, new Vector3(2.15f, 1.6f, FLOOR), new Vector3(2.15f, 2.4f, FLOOR)), "from the same side");
    }

    @Test
    void aTrunkHidesOnlyWhoIsRightBehindIt() {
        var level = field(Blocks.TRUNK, Blocks.TRUNK);
        assertFalse(clear(level, 2, 4));
        assertTrue(clear(level, new Vector3(2, 2.3f, FLOOR), new Vector3(4, 2.3f, FLOOR)), "past it, on its tile");
    }

    @Test
    void aVaseHidesWhoIsRightBehindItButNotItself() {
        var level = field(Blocks.VASE);
        assertFalse(clear(level, 2, 4));
        assertTrue(clear(level, new Vector3(2, 2.4f, FLOOR), new Vector3(4, 2.4f, FLOOR)), "past it, on its tile");
        var from = new Vector3(2, 2, FLOOR + 0.5f);
        var shape = Blocks.VASE.shape();
        var body = new Hitbox(shape.half(), shape.top());
        assertFalse(Sight.clear(level, from, new Vector3(3, 2, FLOOR), body));
        assertTrue(Sight.clearToTile(level, from, new Vector3(3, 2, FLOOR), body));
        assertFalse(Sight.clearToTile(level, from, new Vector3(5, 2, FLOOR), body), "another one behind it");
    }

    /**
     * From middle to middle the line touches the very corner of the block.
     */
    @Test
    void aLedgeOneBlockUpDoesNotHideWhoStandsNearItsEdge() {
        var level = field(3, 6, Blocks.GRASS);
        for (float below : new float[]{2, 2.15f})
            for (float above : new float[]{2.6f, 3, 3.1f})
                assertTrue(clear(level, new Vector3(below, 2, FLOOR), new Vector3(above, 2, FLOOR + 1)),
                    below + " to " + above);
    }

    /**
     * The only case where one gets to the other and not the other way round: the blow starts at the middle of the body,
     * so from above it starts over the edge.
     */
    @Test
    void whoStandsFurtherBackOnALedgeReachesDownButIsNotReached() {
        var level = field(3, 6, Blocks.GRASS);
        var below = new Vector3(2, 2, FLOOR);
        var above = new Vector3(3.8f, 2, FLOOR + 1);
        assertTrue(Sight.clear(level, Hitbox.ACTOR.middle(above), below, Hitbox.ACTOR));
        assertFalse(Sight.clear(level, Hitbox.ACTOR.middle(below), above, Hitbox.ACTOR));
    }

    @Test
    void aLedgeTwoBlocksUpHidesWhoStandsBackFromItsEdge() {
        var level = field(3, 6, Blocks.GRASS, Blocks.GRASS);
        assertTrue(clear(level, new Vector3(2, 2, FLOOR), new Vector3(2.6f, 2, FLOOR + 2)), "at the edge");
        assertFalse(clear(level, new Vector3(2, 2, FLOOR), new Vector3(4, 2, FLOOR + 2)));
    }

    @Test
    void aBridgeIsBetweenWhoIsOnItAndWhoIsUnderIt() {
        var level = field(0, 6, Blocks.AIR, Blocks.GRASS);
        var under = new Vector3(3, 2, FLOOR);
        assertFalse(clear(level, under, new Vector3(3, 2, FLOOR + 2)));
        assertFalse(clear(level, under, new Vector3(4, 2, FLOOR + 2)));
        assertTrue(clear(level, under, new Vector3(4, 2, FLOOR)), "both under it");
        assertTrue(clear(level, new Vector3(2, 2, FLOOR + 2), new Vector3(4, 2, FLOOR + 2)), "both on it");
    }

    @Test
    void aShotHasOneLineOnly() {
        var level = field(3, 6, Blocks.GRASS);
        var from = new Vector3(2, 2, FLOOR + 0.5f);
        assertFalse(Sight.clear(level, from, new Vector3(4, 2, FLOOR + 1)));
        assertTrue(Sight.clear(level, from, new Vector3(3, 2, FLOOR + 2)));
    }

    @Test
    void clearForGoesOnBehindWhatOnlyFillsItsOwnTile() {
        var from = new Vector3(1, 2, FLOOR + 0.5f);
        assertEquals(1.5f, Sight.clearFor(field(Blocks.WALL), from, FLOOR, 1, 0, 4), 0.11f);
        assertEquals(4, Sight.clearFor(field(Blocks.HALF_GRASS), from, FLOOR, 1, 0, 4), 1e-6f);
        assertEquals(4, Sight.clearFor(field(), from, FLOOR, 1, 0, 4), 1e-6f);
    }
}
