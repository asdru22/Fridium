package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.BlockShape;
import io.github.asdru22.fridium.content.blocks.behaviour.Struck;
import io.github.asdru22.fridium.physics.Ground;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The blocks stacked on one tile of a {@link Level}, each with a {@link BlockShape} of its own, and what follows from
 * them: where one may stand, where there is room, what stops a projectile. Never changes: a tile that changes gets
 * another one, so levels may share them.
 * <p>
 * What is on the tile depends on who asks: on the footprint, a circle {@code radius} tiles around its middle, which is
 * ({@code df}, {@code dg}) tiles off the middle of the tile; {@code radius} is 0 for a point. Whoever asks touches the
 * tile, so a shape as wide as it is always under them. Asked without a footprint, it answers for those shapes
 * alone, as for someone beside a trunk.
 */
public final class TileStack {
    /**
     * A hole in the map.
     */
    public static final TileStack HOLE = new TileStack(List.of());

    private final List<BlockState> blocks;
    /**
     * Its shapes as wide as the tile: all there is on nearly every tile.
     */
    private final Runs wide;
    /**
     * What of {@link #wide} one aims at.
     */
    private final Runs aimed;
    /**
     * Its narrower shapes, widest first, and {@link #wide}, and what is under a footprint that reaches as far as each
     * of them. All shapes are around the middle of the tile, so whoever reaches one reaches the wider ones too.
     */
    private final float[] halves;
    private final Runs[] reached;
    private final boolean closed;

    /**
     * A tile of the blocks {@code stack}, bottom first. Only the top one may {@link BlockDef#capsStack cap} the stack, though
     * something endless may still go over it, and something {@link BlockDef#flat flat} over a half block; it may not be
     * {@link BlockDef#air air}. What is flat lies on another block.
     *
     * @throws IllegalArgumentException if they do not stack so
     */
    public TileStack(List<BlockState> stack) {
        // What is in the way never depends on a block's variant.
        var blocks = stack.stream().map(BlockState::block).toList();
        if (!blocks.isEmpty() && blocks.getLast().air()) throw new IllegalArgumentException("Stack topped by air");
        for (int i = 0; i < blocks.size(); i++) {
            var block = blocks.get(i);
            var under = i == 0 ? null : blocks.get(i - 1);
            if (block.flat() && (under == null || under.air() || under.flat()))
                throw new IllegalArgumentException("Block " + block.id() + " must lie on another");
            if (under != null && under.capsStack() && !block.shape().endless() && !block.flat())
                throw new IllegalArgumentException("Block " + under.id() + " must top its stack");
        }
        this.blocks = List.copyOf(stack);
        wide = Runs.of(blocks, block -> block.shape().wide());
        aimed = Runs.of(blocks, block -> block.shape().wide() && !block.hidden() && !block.seeThrough());
        var narrow = blocks.stream().map(BlockDef::shape).filter(shape -> !shape.empty() && !shape.wide())
            .map(BlockShape::half).distinct().sorted((a, b) -> Float.compare(b, a)).toList();
        halves = new float[narrow.size()];
        reached = new Runs[halves.length];
        for (int i = 0; i < halves.length; i++) {
            float half = halves[i] = narrow.get(i);
            reached[i] = Runs.of(blocks, block -> block.shape().half() >= half);
        }
        closed = Float.isNaN(under(0, 0, 0).floor(Float.POSITIVE_INFINITY));
    }

    /**
     * What is under a footprint.
     */
    private Runs under(float df, float dg, float radius) {
        var under = wide;
        for (int i = 0; i < halves.length; i++) {
            if (!Ground.reaches(df, dg, radius, halves[i])) break;
            under = reached[i];
        }
        return under;
    }

    /**
     * Its blocks, bottom first; none for a hole.
     */
    public List<BlockState> blocks() {
        return blocks;
    }

    /**
     * Height of the ground on it, the top of its highest block one aims at: not of a barrier over it, nor of a tree or a
     * vase on it. 0 for a hole.
     */
    public float top() {
        return aimed.tops.length == 0 ? 0 : aimed.tops[aimed.tops.length - 1];
    }

    /**
     * Height of the highest thing on it one points at: its {@link #top}, or a block over that which hears attacks.
     */
    public float pointedTop() {
        float highest = top(), bottom = 0;
        for (var state : blocks) {
            var block = state.block();
            if (!block.behaviours(Struck.class).isEmpty()) highest = Math.max(highest, bottom + block.shape().top());
            bottom += block.height();
        }
        return highest;
    }

    /**
     * Whether nobody ever stands on it, at any height: a hole, or a barrier over all of it.
     */
    public boolean closed() {
        return closed;
    }

    /**
     * Height of the highest place to stand at or below height {@code h} under the footprint; NaN for none.
     */
    public float floor(float df, float dg, float radius, float h) {
        return under(df, dg, radius).floor(h);
    }

    /**
     * Height of the bottom of the lowest shape over the footprint not wholly below height {@code h}: at or under
     * {@code h} when {@code h} is inside it. Infinite with nothing above.
     */
    public float ceiling(float df, float dg, float radius, float h) {
        return under(df, dg, radius).ceiling(h);
    }

    /**
     * Top of the shapes that the point (df, dg) at height {@code h}, above 0, is inside of, infinite under a barrier;
     * NaN in open air.
     */
    public float blockTop(float df, float dg, float h) {
        return under(df, dg, 0).around(h);
    }

    /**
     * {@link #floor(float, float, float, float)} beside a trunk.
     */
    public float floor(float h) {
        return wide.floor(h);
    }

    /**
     * {@link #blockTop(float, float, float)} beside a trunk.
     */
    public float blockTop(float h) {
        return wide.around(h);
    }

    /**
     * Top of the blocks one aims at that height {@code h}, above 0, is inside of; NaN where one looks past.
     */
    public float aimedTop(float h) {
        return aimed.around(h);
    }

    /**
     * Height of the middle of the block that hears attacks, such as a vase, which the point (df, dg) at height {@code h}
     * is in; NaN if it is in none.
     */
    public float strikableMiddle(float df, float dg, float h) {
        float bottom = 0;
        for (var state : blocks) {
            var block = state.block();
            var shape = block.shape();
            if (Math.abs(df) < shape.half() && Math.abs(dg) < shape.half() && h > bottom + shape.bottom()
                && h <= bottom + shape.top() && !block.behaviours(Struck.class).isEmpty())
                return bottom + (shape.bottom() + shape.top()) / 2;
            bottom += block.height();
        }
        return Float.NaN;
    }

    /**
     * Whether height {@code h} is in something without end, such as a barrier.
     */
    public boolean endless(float h) {
        float bottom = 0;
        for (var state : blocks) {
            var block = state.block();
            if (block.shape().endless() && h > bottom + block.shape().bottom()) return true;
            bottom += block.height();
        }
        return false;
    }

    /**
     * Shapes on top of each other with nothing between, bottom first: where each run of them starts and ends.
     */
    private record Runs(float[] bottoms, float[] tops) {
        /**
         * The runs of those shapes in the stack of {@code blocks} that {@code count}.
         */
        static Runs of(List<BlockDef> blocks, Predicate<BlockDef> count) {
            var runs = new ArrayList<float[]>();
            float h = 0;
            for (var block : blocks) {
                var shape = block.shape();
                if (!shape.empty() && count.test(block)) {
                    float bottom = h + shape.bottom();
                    if (runs.isEmpty() || runs.getLast()[1] < bottom) runs.add(new float[]{bottom, bottom});
                    runs.getLast()[1] = Math.max(runs.getLast()[1], h + shape.top());
                }
                h += block.height();
            }
            var bottoms = new float[runs.size()];
            var tops = new float[runs.size()];
            for (int r = 0; r < tops.length; r++) {
                bottoms[r] = runs.get(r)[0];
                tops[r] = runs.get(r)[1];
            }
            return new Runs(bottoms, tops);
        }

        float floor(float h) {
            float floor = Float.NaN;
            for (int r = 0; r < tops.length && tops[r] <= h; r++) if (Float.isFinite(tops[r])) floor = tops[r];
            return floor;
        }

        float ceiling(float h) {
            for (int r = 0; r < tops.length; r++) if (tops[r] > h) return bottoms[r];
            return Float.POSITIVE_INFINITY;
        }

        /**
         * Top of the run that {@code h} is inside of; NaN for none.
         */
        float around(float h) {
            for (int r = 0; r < tops.length; r++) if (bottoms[r] < h && h <= tops[r]) return tops[r];
            return Float.NaN;
        }
    }
}
