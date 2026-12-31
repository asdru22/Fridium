package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NavGridsTest {
    private static final float CLIMB = 0.5f;
    private static final Hitbox BIG = Enemies.ORC_WARLORD.hitbox();
    private static final List<BlockState> GRASS = Blocks.stack(Blocks.GRASS);
    private static final List<BlockState> WALL = Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER);

    /**
     * Grass 8 by 7, cut in two along g = 3 by a wall nobody gets over, open at the tile f = 3.
     */
    private final Level level = cut();
    private final NavGrids grids = new NavGrids(level);

    private static Level cut() {
        var b = Level.builder(8, 7);
        for (int f = 0; f < 8; f++) for (int g = 0; g < 7; g++) b.column(f, g, g == 3 && f != 3 ? WALL : GRASS);
        return b.build();
    }

    private boolean passes(Hitbox body) {
        var path = new Array<Vector2>();
        return grids.of(body).findPath(new Vector3(3, 1, 1), new Vector3(3, 5, 1), CLIMB, path);
    }

    private void change(int f, List<BlockState> blocks) {
        level.change(new TileChange(f, 3, blocks));
        grids.update(f, 3);
    }

    @Test
    void aGapOfOneTileIsAWayForOneOfNormalSizeOnly() {
        assertTrue(passes(Hitbox.ACTOR));
        assertFalse(passes(BIG));
    }

    @Test
    void everyGridFollowsATileThatChanges() {
        // Both made before.
        passes(Hitbox.ACTOR);
        passes(BIG);
        change(4, GRASS);
        assertTrue(passes(Hitbox.ACTOR));
        assertTrue(passes(BIG), "two tiles wide now");
        change(3, WALL);
        assertTrue(passes(Hitbox.ACTOR));
        assertFalse(passes(BIG));
        change(4, WALL);
        assertFalse(passes(Hitbox.ACTOR));
        assertFalse(passes(BIG));
    }

    @Test
    void thereIsOneGridForEachSize() {
        assertSame(grids.of(Hitbox.ACTOR), grids.of(Hitbox.ACTOR.scaled(1)));
        assertNotSame(grids.of(Hitbox.ACTOR), grids.of(BIG));
    }
}
