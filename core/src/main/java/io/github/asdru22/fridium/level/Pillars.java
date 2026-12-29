package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * The pillars of a level that may still fall: a {@link BlockDef#brittle} block standing on something. Read from the level
 * alone, so what follows from them is right after a reload and in a kept match, with nothing else to save. A level in
 * play only opens up ({@link LevelChanger}), so a pillar never appears: one that fell is gone for good.
 */
public final class Pillars {
    private Pillars() {
    }

    /**
     * The tile of every pillar of {@code level} that stands now.
     */
    public static List<GridPoint2> standing(Level level) {
        var found = new ArrayList<GridPoint2>();
        for (int f = 0; f < level.width(); f++)
            for (int g = 0; g < level.height(); g++) if (stands(level, f, g)) found.add(new GridPoint2(f, g));
        return found;
    }

    /**
     * Whether a pillar stands on tile (f, g) of {@code level}; false outside it.
     */
    public static boolean stands(Level level, int f, int g) {
        return foot(level, f, g).isPresent();
    }

    /**
     * What tile (f, g) becomes when its pillar falls: what the pillar stood on.
     *
     * @throws IllegalArgumentException if none stands there
     */
    public static TileChange fall(Level level, int f, int g) {
        int foot = foot(level, f, g).orElseThrow(() -> new IllegalArgumentException("No pillar at " + f + ", " + g));
        return new TileChange(f, g, level.column(f, g).subList(0, foot), null);
    }

    /**
     * How many blocks the pillar on tile (f, g) stands on. A brittle block at the very bottom is no pillar: nothing would
     * be left but a hole.
     */
    private static OptionalInt foot(Level level, int f, int g) {
        if (!level.inside(f, g)) return OptionalInt.empty();
        var blocks = level.column(f, g);
        for (int i = 0; i < blocks.size(); i++) if (blocks.get(i).brittle()) return i == 0 ? OptionalInt.empty() : OptionalInt.of(i);
        return OptionalInt.empty();
    }
}
