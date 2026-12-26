package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;

import java.util.ArrayList;
import java.util.List;

/**
 * The blocks stacked on one tile of a {@link io.github.asdru22.fridium.Level} and what follows from them: how high it
 * is, where it leaves room to stand, and whether anyone may enter it at all. Never changes: a tile that changes gets
 * another one, so levels may share them.
 */
public final class Column {
    /**
     * A hole in the map.
     */
    public static final Column HOLE = new Column(List.of());

    private final List<BlockDef> blocks;
    private final float top;
    /**
     * Its runs of blocks with no air between, bottom first: where each starts and ends, in height.
     */
    private final float[] bottoms, tops;
    private final boolean solid, sealed;

    /**
     * A stack of {@code blocks}, bottom first. Only the top one may {@link BlockDef#capsStack cap} the stack, and it may
     * not be {@link BlockDef#air air}.
     *
     * @throws IllegalArgumentException if they do not stack so
     */
    public Column(List<BlockDef> blocks) {
        if (!blocks.isEmpty() && blocks.getLast().air()) throw new IllegalArgumentException("Stack topped by air");
        for (int i = 0; i < blocks.size() - 1; i++)
            if (blocks.get(i).capsStack())
                throw new IllegalArgumentException("Block " + blocks.get(i).id() + " must top its stack");
        this.blocks = List.copyOf(blocks);
        float h = 0;
        boolean wall = blocks.isEmpty(), closed = false;
        var runs = new ArrayList<float[]>();
        for (var block : blocks) {
            if (!block.air()) {
                if (runs.isEmpty() || runs.getLast()[1] != h) runs.add(new float[]{h, h});
                runs.getLast()[1] = h + block.height();
            }
            h += block.height();
            wall |= block.solid();
            closed |= block.sealed();
        }
        top = h;
        solid = wall;
        sealed = closed;
        bottoms = new float[runs.size()];
        tops = new float[runs.size()];
        for (int r = 0; r < runs.size(); r++) {
            bottoms[r] = runs.get(r)[0];
            tops[r] = runs.get(r)[1];
        }
    }

    /**
     * Its blocks, bottom first; none for a hole.
     */
    public List<BlockDef> blocks() {
        return blocks;
    }

    /**
     * Height of its top, 0 for a hole.
     */
    public float top() {
        return top;
    }

    /**
     * Whether actors never enter it: it holds a solid block, or is a hole.
     */
    public boolean solid() {
        return solid;
    }

    /**
     * Whether projectiles stop at its edge at any height, see {@link BlockDef#sealed}.
     */
    public boolean sealed() {
        return sealed;
    }

    /**
     * Height of the highest block top at or below height {@code h}; NaN for none.
     */
    public float floor(float h) {
        float floor = Float.NaN;
        for (int r = 0; r < tops.length && tops[r] <= h; r++) floor = tops[r];
        return floor;
    }

    /**
     * Height of the bottom of the lowest block not wholly below height {@code h}; infinite with nothing above.
     */
    public float ceiling(float h) {
        for (int r = 0; r < tops.length; r++) if (tops[r] > h) return bottoms[r];
        return Float.POSITIVE_INFINITY;
    }

    /**
     * Top of the block that height {@code h}, above 0, is inside of; NaN in open air.
     */
    public float blockTop(float h) {
        for (int r = 0; r < tops.length; r++) if (bottoms[r] < h && h <= tops[r]) return tops[r];
        return Float.NaN;
    }

    /**
     * The top of its lowest run of blocks with {@code clearance} of room above it, else its top.
     */
    public float walkTop(float clearance) {
        for (int r = 0; r < tops.length - 1; r++) if (bottoms[r + 1] - tops[r] >= clearance) return tops[r];
        return top;
    }

    /**
     * Whether everyone who had room on a tile with {@code before} still has it with this in its place, on the same
     * floor or a lower one: no block is where there was none, and it is not solid or without a floor at the bottom
     * unless it was so before. Nobody is ever in a solid column, so anything may follow one.
     */
    public boolean opens(Column before) {
        if (before.solid) return true;
        if (solid || bottoms[0] > before.bottoms[0]) return false;
        for (int r = 0; r < tops.length; r++) if (!before.holds(bottoms[r], tops[r])) return false;
        return true;
    }

    /**
     * Whether one of its runs of blocks covers all from {@code bottom} to {@code top}.
     */
    private boolean holds(float bottom, float top) {
        for (int r = 0; r < tops.length; r++) if (bottoms[r] <= bottom && top <= tops[r]) return true;
        return false;
    }
}
