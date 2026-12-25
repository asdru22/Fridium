package io.github.asdru22.fridium.net.rtc;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Snapshots over a channel that loses and swaps them, around the messages that start a level: a {@code LevelData}, then
 * the {@code Welcome} to the own hero.
 */
class FleetingGateTest {
    private final List<String> handedOn = new ArrayList<>();
    private final FleetingGate<String> gate = new FleetingGate<>(handedOn::add);

    @Test
    void aSnapshotOlderThanTheNewestIsDropped() {
        gate.add(0, 0, "a0");
        gate.add(2, 0, "a2");
        gate.add(1, 0, "a1");
        gate.add(2, 0, "a2 again");
        gate.add(5, 0, "a5");
        assertEquals(List.of("a0", "a2", "a5"), handedOn, "a lost one holds up nothing");
    }

    @Test
    void aLateSnapshotOfTheLastLevelNeverReachesTheNext() {
        gate.add(0, 0, "old 0");
        gate.milestone();
        gate.add(1, 0, "old 1");
        assertEquals(List.of("old 0"), handedOn);
        gate.add(2, 1, "new 2");
        assertEquals(List.of("old 0", "new 2"), handedOn);
    }

    @Test
    void aSnapshotThatOvertakesItsLevelWaitsForItAndTheWelcome() {
        gate.add(0, 0, "old 0");
        gate.add(3, 2, "new 3");
        gate.add(2, 2, "new 2");
        gate.add(1, 0, "old 1");
        assertEquals(List.of("old 0", "old 1"), handedOn, "the old level goes on until the new one is here");
        gate.milestone();
        assertEquals(2, handedOn.size(), "without its welcome, the own hero would look like someone else's");
        gate.milestone();
        assertEquals(List.of("old 0", "old 1", "new 2", "new 3"), handedOn);
    }

    @Test
    void levelsThatFollowQuicklyKeepTheirOwnSnapshots() {
        gate.add(0, 1, "first");
        gate.add(1, 2, "second");
        gate.milestone();
        assertEquals(List.of("first"), handedOn);
        gate.milestone();
        assertEquals(List.of("first", "second"), handedOn);
    }

    @Test
    void onlyTheNewestWaitForALevelThatTakesLong() {
        int sent = FleetingGate.WAITING + 10;
        for (int i = 0; i < sent; i++) gate.add(i, 1, "s" + i);
        gate.milestone();
        assertEquals(FleetingGate.WAITING, handedOn.size());
        assertEquals("s" + (sent - 1), handedOn.getLast());
    }
}
