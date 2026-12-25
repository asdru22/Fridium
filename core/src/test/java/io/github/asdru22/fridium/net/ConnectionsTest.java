package io.github.asdru22.fridium.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionsTest {
    private final Connections connections = new Connections();

    private static final class Recorder implements Link {
        final List<Object> sent = new ArrayList<>();

        @Override
        public void send(Object message) {
            sent.add(message);
        }

        @Override
        public void close() {
        }
    }

    @Test
    void eachClientHasAnIdOfItsOwnThatIsNeverUsedAgain() {
        int ann = connections.add(new Recorder()), bob = connections.add(new Recorder());
        connections.remove(ann);
        int cat = connections.add(new Recorder());
        assertEquals(3, List.of(ann, bob, cat).stream().distinct().count());
        assertTrue(ann > 0, "-1 means nobody elsewhere");
        assertFalse(connections.contains(ann));
        assertArrayEquals(new int[]{bob, cat}, connections.connections());
    }

    @Test
    void sendsToOneOrToAllStillConnected() {
        Recorder ann = new Recorder(), bob = new Recorder();
        int annId = connections.add(ann), bobId = connections.add(bob);
        connections.toOne(annId, "one");
        connections.toAll("all");
        connections.remove(bobId);
        connections.toOne(bobId, "late");
        connections.toAll("again");
        assertEquals(List.of("one", "all", "again"), ann.sent);
        assertEquals(List.of("all"), bob.sent);
    }
}
