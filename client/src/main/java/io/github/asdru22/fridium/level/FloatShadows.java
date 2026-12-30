package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Where floating blocks cast their shadows: every block with {@link BlockDef#air air} right under it casts one
 * straight down, onto the top of the highest block under that air in its own stack. A block floating over a hole has
 * nothing to cast on. Knows which tiles have a shadow at which height, so neighbouring shadows can join into one.
 */
public final class FloatShadows {
    private final List<Shadow> shadows;
    private final Set<Long> keys = new HashSet<>();

    private FloatShadows(List<Shadow> shadows) {
        this.shadows = List.copyOf(shadows);
        for (var s : shadows) keys.add(key(s.f(), s.g(), s.surface()));
    }

    /**
     * The shadows of a grid {@code width} by {@code height} tiles whose stacks {@code columns} gives.
     */
    public static FloatShadows of(int width, int height, Columns columns) {
        var shadows = new ArrayList<Shadow>();
        for (int f = 0; f < width; f++) {
            for (int g = 0; g < height; g++) {
                float h = 0, surface = -1;
                boolean overAir = false;
                for (var state : columns.column(f, g)) {
                    var block = state.block();
                    if (block.air()) {
                        overAir = true;
                    } else {
                        if (overAir && surface >= 0) shadows.add(new Shadow(f, g, surface, h - surface));
                        overAir = false;
                        surface = h + block.height();
                    }
                    h += block.height();
                }
            }
        }
        return new FloatShadows(shadows);
    }

    public List<Shadow> all() {
        return shadows;
    }

    /**
     * Whether tile (f, g) has a shadow lying at height {@code surface}.
     */
    public boolean has(int f, int g, float surface) {
        return keys.contains(key(f, g, surface));
    }

    private static long key(int f, int g, float surface) {
        // Surfaces are whole blocks: a half block only tops a stack, so nothing floats over one.
        return ((long) (f & 0xffffff) << 40) | ((long) (g & 0xffffff) << 16) | (Math.round(surface * 2) & 0xffff);
    }

    /**
     * The blocks of tile (f, g), bottom first; empty outside the grid.
     */
    public interface Columns {
        List<BlockState> column(int f, int g);
    }

    /**
     * A shadow on the top of tile (f, g), which is at height {@code surface}, cast by a block {@code gap} blocks above
     * it.
     */
    public record Shadow(int f, int g, float surface, float gap) {
    }
}
