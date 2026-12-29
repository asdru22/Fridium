package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BiConsumer;

/**
 * Client side: follows the server's level as it changes, on two levels. The own hero is ahead of everything else on
 * screen, so its prediction needs a changed tile at once: the next snapshot may have the hero walking where a pillar
 * was. The rest is drawn some ticks behind ({@link SnapshotTimeline}), so the level players see changes only when they
 * see the tick it happened on: a pillar must not be gone before the boss is seen running into it. For those few ticks
 * the own hero may walk into a pillar still drawn.
 */
public final class LevelSync {
    private final Level newest, drawn;
    private final BiConsumer<World, TileChange> shown;
    /**
     * Changes not drawn yet, oldest first.
     */
    private final Array<Protocol.TileChanged> pending = new Array<>();

    /**
     * Keeps {@code newest}, for prediction, as the server's level is, and {@code drawn}, another copy, as it was at the
     * tick being drawn. Tells {@code shown} of each change just made to {@code drawn}.
     */
    public LevelSync(Level newest, Level drawn, BiConsumer<World, TileChange> shown) {
        if (newest == drawn) throw new IllegalArgumentException("Prediction and drawing need a level each");
        this.newest = newest;
        this.drawn = drawn;
        this.shown = shown;
    }

    /**
     * The server changed a tile.
     */
    void received(Protocol.TileChanged message) {
        newest.change(TileChange.of(message));
        pending.add(message);
    }

    /**
     * Shows the changes made up to server tick {@code tick}, the one being drawn.
     */
    void show(World world, float tick) {
        while (!pending.isEmpty() && pending.first().tick <= tick) {
            var change = TileChange.of(pending.removeIndex(0));
            drawn.change(change);
            shown.accept(world, change);
        }
    }
}
