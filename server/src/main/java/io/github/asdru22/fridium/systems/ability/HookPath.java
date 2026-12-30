package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;

/**
 * How far a grappling hook thrown straight ahead flies, and what it holds on to there: the first block players see that
 * stands in its way, where its {@link io.github.asdru22.fridium.content.blocks.BlockShape shape} is, so it flies past a
 * trunk it does not meet. It holds nothing at the end of its way, and where no actor may go but no block is seen: at
 * the edge of the map, over a hole and at an invisible wall.
 *
 * @param held the block it holds; null for none
 */
record HookPath(Vector3 end, float length, Held held) {
    /**
     * Tiles between two edges that still count as crossed together, at a corner.
     */
    private static final float CORNER = 1e-4f;

    /**
     * A block a hook holds.
     *
     * @param tile the tile it is on
     * @param half tiles from the middle of the tile to the side the hook is in
     */
    record Held(GridPoint2 tile, float half) {
    }

    /**
     * The way of a hook thrown from {@code from}, at the height it flies, along {@code dir}, a unit vector, for up to
     * {@code reach} tiles. What it is thrown from inside of never stops it.
     */
    static HookPath of(Level level, Vector3 from, Vector2 dir, float reach) {
        int f = Ground.tile(from.x), g = Ground.tile(from.y);
        float at = 0;
        while (true) {
            float bottom = 0, nearest = Float.POSITIVE_INFINITY;
            Held held = null;
            for (var state : level.column(f, g)) {
                var block = state.block();
                var shape = block.shape();
                if (bottom + shape.bottom() < from.z && from.z <= bottom + shape.top()) {
                    float into = into(from, dir, f, g, shape.half());
                    if (into < nearest) {
                        nearest = into;
                        held = block.hidden() ? null : new Held(new GridPoint2(f, g), shape.half());
                    }
                }
                bottom += block.height();
            }
            if (nearest < reach) return ending(from, dir, nearest, held);

            float toF = toEdge(from.x, dir.x, f), toG = toEdge(from.y, dir.y, g);
            at = Math.max(at, Math.min(toF, toG));
            if (at >= reach) return ending(from, dir, reach, null);
            if (toF <= at + CORNER) f += dir.x > 0 ? 1 : -1;
            if (toG <= at + CORNER) g += dir.y > 0 ? 1 : -1;
            // A hole, or the edge of the map.
            if (level.column(f, g).isEmpty()) return ending(from, dir, at, null);
        }
    }

    private static HookPath ending(Vector3 from, Vector2 dir, float length, Held held) {
        return new HookPath(new Vector3(from.x + dir.x * length, from.y + dir.y * length, from.z), length, held);
    }

    /**
     * Tiles along the way until it leaves {@code tile} on one axis; infinite if it never does.
     */
    private static float toEdge(float from, float dir, int tile) {
        return dir == 0 ? Float.POSITIVE_INFINITY : (tile + Math.copySign(0.5f, dir) - from) / dir;
    }

    /**
     * Tiles along the way until it is in the box {@code half} tiles to each side of the middle of tile (f, g); infinite
     * if it passes it, or starts in it.
     */
    private static float into(Vector3 from, Vector2 dir, int f, int g, float half) {
        float inF = side(from.x, dir.x, f, half, -1), inG = side(from.y, dir.y, g, half, -1);
        float in = Math.max(inF, inG);
        float out = Math.min(side(from.x, dir.x, f, half, 1), side(from.y, dir.y, g, half, 1));
        // A hair over none, as rounding has it enter and leave a corner at once.
        return in >= -CORNER && in <= out + CORNER ? Math.max(0, in) : Float.POSITIVE_INFINITY;
    }

    /**
     * Tiles along the way until it crosses the near ({@code which} -1) or the far (1) side of the box on one axis. Going
     * along the sides, it is between them always, or never.
     */
    private static float side(float from, float dir, int tile, float half, int which) {
        if (dir != 0) return (tile + which * Math.copySign(half, dir) - from) / dir;
        boolean between = Math.abs(from - tile) <= half;
        return which * (between ? Float.POSITIVE_INFINITY : Float.NEGATIVE_INFINITY);
    }
}
