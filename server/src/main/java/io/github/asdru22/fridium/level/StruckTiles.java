package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.content.blocks.behaviour.Struck;
import io.github.asdru22.fridium.content.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Where a level has blocks that hear attacks, kept as it changes, so that no attack has to look through a big level for
 * the few vases in it.
 */
public final class StruckTiles {
    private final Level level;
    private final Set<GridPoint2> tiles = new LinkedHashSet<>();

    /**
     * Those of {@code level} as it is now.
     */
    public StruckTiles(Level level) {
        this.level = level;
        for (int f = 0; f < level.width(); f++) for (int g = 0; g < level.height(); g++) changed(f, g);
    }

    /**
     * Tile (f, g) of the level is another one now.
     */
    public void changed(int f, int g) {
        var tile = new GridPoint2(f, g);
        if (level.column(f, g).stream().anyMatch(state -> !state.block().behaviours(Struck.class).isEmpty())) tiles.add(tile);
        else tiles.remove(tile);
    }

    /**
     * A copy, so the level may change while going through it.
     */
    List<GridPoint2> now() {
        return tiles.isEmpty() ? List.of() : new ArrayList<>(tiles);
    }
}
