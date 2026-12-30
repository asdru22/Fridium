package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.List;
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
    /**
     * Told of each change just made to {@link #drawn}, in this order.
     */
    private final List<BiConsumer<World, TileChange>> followers = new ArrayList<>();
    /**
     * Changes not drawn yet, oldest first.
     */
    private final Array<Protocol.TileChanged> pending = new Array<>();
    private int drawnTick;

    /**
     * Keeps {@code newest}, for prediction, as the server's level is, and {@code drawn}, another copy, as it was at the
     * tick being drawn.
     */
    public LevelSync(Level newest, Level drawn) {
        if (newest == drawn) throw new IllegalArgumentException("Prediction and drawing need a level each");
        this.newest = newest;
        this.drawn = drawn;
    }

    /**
     * Tells {@code follower} of every change from now on, just after it was made to the drawn level and after those
     * added before: for what is worked out from that level and kept, and for what is seen and heard of the change.
     */
    public LevelSync follow(BiConsumer<World, TileChange> follower) {
        followers.add(follower);
        return this;
    }

    /**
     * The server tick being drawn, for blocks that look different as time goes on
     * ({@link io.github.asdru22.fridium.content.blocks.BlockLook}).
     */
    public int drawnTick() {
        return drawnTick;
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
        drawnTick = (int) tick;
        while (!pending.isEmpty() && pending.first().tick <= tick) {
            var change = TileChange.of(pending.removeIndex(0));
            drawn.change(change);
            for (var follower : followers) follower.accept(world, change);
        }
    }
}
