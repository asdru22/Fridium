package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotTimelineTest {
    private static final float DELAY = 3;
    private final SnapshotTimeline timeline = new SnapshotTimeline(DELAY);

    private void add(int tick) {
        var s = new Protocol.Snapshot();
        s.tick = tick;
        timeline.add(s);
    }

    @Test
    void drawsTheDelayBehindTheNewestSnapshotBetweenTheTwoAroundIt() {
        for (int tick = 1000; tick <= 1100; tick += 10) add(tick);
        timeline.advance(0);

        float drawn = timeline.renderTick();
        assertEquals(1100 - DELAY, drawn);
        int from = timeline.from().tick, to = timeline.to().tick;
        assertTrue(from <= drawn && drawn < to, from + " " + drawn + " " + to);
        assertEquals(10, to - from);
        assertEquals((drawn - from) / 10, timeline.alpha(), 1e-4f);
        assertEquals(1100, timeline.newest().tick);
    }

    @Test
    void movesOnAtTheServersPace() {
        add(1000);
        timeline.advance(0);
        float before = timeline.renderTick();
        timeline.advance(Network.TICK);
        assertEquals(before + 1, timeline.renderTick(), 1e-3f);
    }

    @Test
    void neverPassesTheNewestSnapshot() {
        add(1000);
        timeline.advance(0);
        timeline.advance(10);
        assertEquals(1000, timeline.renderTick());
        assertSame(timeline.from(), timeline.to());
        assertEquals(1, timeline.alpha());
    }

    @Test
    void jumpsWhenItFellFarBehind() {
        add(1000);
        timeline.advance(0);
        add(2000);
        timeline.advance(Network.TICK);
        assertEquals(2000 - DELAY, timeline.renderTick());
        assertEquals(1000, timeline.from().tick, "the snapshot just before the drawn moment stays");
    }
}
