package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;

/**
 * How far a grappling hook thrown straight ahead flies, and what it holds on to there: the first block players see that
 * stands in its way. It holds nothing at the end of its range, and where no actor may go but no block is seen: at the
 * edge of the map, over a hole and at an invisible wall.
 *
 * @param tile the tile of the block it holds; null for none
 */
record HookPath(Vector3 end, float length, GridPoint2 tile) {
    /**
     * Tiles between two edges that still count as crossed together, at a corner.
     */
    private static final float CORNER = 1e-4f;

    /**
     * The way of a hook thrown from {@code from}, at the height it flies, along {@code dir}, a unit vector, for up to
     * {@code range} tiles. The tile it is thrown from never stops it.
     */
    static HookPath of(Level level, Vector3 from, Vector2 dir, float range) {
        int f = Ground.tile(from.x), g = Ground.tile(from.y);
        while (true) {
            float toF = toEdge(from.x, dir.x, f), toG = toEdge(from.y, dir.y, g), at = Math.max(0, Math.min(toF, toG));
            if (at >= range) return ending(from, dir, range, null);
            if (toF <= at + CORNER) f += dir.x > 0 ? 1 : -1;
            if (toG <= at + CORNER) g += dir.y > 0 ? 1 : -1;
            if (blockSeen(level, f, g, from.z)) return ending(from, dir, at, new GridPoint2(f, g));
            if (level.solid(f, g)) return ending(from, dir, at, null);
        }
    }

    private static HookPath ending(Vector3 from, Vector2 dir, float length, GridPoint2 tile) {
        return new HookPath(new Vector3(from.x + dir.x * length, from.y + dir.y * length, from.z), length, tile);
    }

    /**
     * Tiles along the way until it leaves {@code tile} on one axis; infinite if it never does.
     */
    private static float toEdge(float from, float dir, int tile) {
        return dir == 0 ? Float.POSITIVE_INFINITY : (tile + Math.copySign(0.5f, dir) - from) / dir;
    }

    /**
     * Whether height {@code h} is inside a block of tile (f, g) that players see.
     */
    private static boolean blockSeen(Level level, int f, int g, float h) {
        float bottom = 0;
        for (var block : level.column(f, g)) {
            float top = bottom + block.height();
            if (bottom < h && h <= top) return !block.air() && !block.hidden();
            bottom = top;
        }
        return false;
    }
}
