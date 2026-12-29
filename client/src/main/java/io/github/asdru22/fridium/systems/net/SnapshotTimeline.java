package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Client side: the snapshots received and the server moment being drawn, a fixed delay behind the newest
 * one. The moment advances at the server's pace and eases toward where it should be, so movement
 * stays smooth at any frame rate; it jumps there when it drifts too far.
 */
final class SnapshotTimeline {
    /**
     * Ticks the drawn moment may drift from where it should be before it jumps there instead of easing.
     */
    private static final float RESYNC = Network.TICK_RATE / 4f;
    /**
     * Share per second of the drift eased away, so the drawn moment follows the server's pace without jumps.
     */
    private static final float CATCH_UP = 4;

    /**
     * Ticks the drawn moment is behind the newest snapshot.
     */
    private final float delay;
    /**
     * Snapshots from the one just before the drawn moment to the newest, oldest first.
     */
    private final Array<Protocol.Snapshot> snapshots = new Array<>();
    /**
     * The server tick being drawn, with a fraction; negative before the first snapshot.
     */
    private float renderTick = -1;
    private Protocol.Snapshot from, to;
    private float alpha;

    /**
     * Draws {@code delay} ticks behind the newest snapshot.
     */
    SnapshotTimeline(float delay) {
        this.delay = delay;
    }

    void add(Protocol.Snapshot s) {
        snapshots.add(s);
    }

    boolean isEmpty() {
        return snapshots.isEmpty();
    }

    /**
     * Moves the drawn moment on by {@code delta} seconds, finds the two snapshots around it and drops older ones. Call
     * only when not {@link #isEmpty()}.
     */
    void advance(float delta) {
        int newest = snapshots.peek().tick;
        float target = newest - delay;
        if (renderTick < 0 || Math.abs(target - renderTick) > RESYNC) renderTick = target;
        else renderTick += delta * Network.TICK_RATE + (target - renderTick) * Math.min(1, delta * CATCH_UP);
        renderTick = Math.min(renderTick, newest);

        // The two snapshots around the drawn moment; both the newest once it is past every snapshot.
        var a = snapshots.first();
        var b = a;
        for (var s : snapshots) {
            b = s;
            if (s.tick > renderTick) break;
            a = s;
        }
        while (snapshots.first() != a) snapshots.removeIndex(0);
        from = a;
        to = b;
        alpha = b.tick == a.tick ? 1 : Math.clamp((renderTick - a.tick) / (b.tick - a.tick), 0f, 1f);
    }

    /**
     * The snapshot at or just before the drawn moment.
     */
    Protocol.Snapshot from() {
        return from;
    }

    /**
     * The snapshot just after the drawn moment, or {@link #from()} once it is past every snapshot.
     */
    Protocol.Snapshot to() {
        return to;
    }

    /**
     * How far the drawn moment is from {@link #from()} to {@link #to()}, from 0 to 1.
     */
    float alpha() {
        return alpha;
    }

    Protocol.Snapshot newest() {
        return snapshots.peek();
    }

    /**
     * The server tick being drawn, with a fraction.
     */
    float renderTick() {
        return renderTick;
    }
}
