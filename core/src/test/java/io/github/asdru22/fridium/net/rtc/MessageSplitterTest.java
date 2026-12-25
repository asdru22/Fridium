package io.github.asdru22.fridium.net.rtc;

import io.github.asdru22.fridium.net.Network;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MessageSplitterTest {
    private final MessageJoiner joiner = new MessageJoiner(Network.OBJECT_BUFFER);

    private static byte[] message(int size) {
        var bytes = new byte[size];
        new Random(size).nextBytes(bytes);
        return bytes;
    }

    @Test
    void messagesOfAnySizeComeBackWhole() {
        int body = MessageSplitter.PART - 1;
        // One after the other through the same joiner, as over a channel.
        for (int size : new int[]{0, 1, body - 1, body, body + 1, 2 * body, 2 * body + 1, Network.OBJECT_BUFFER}) {
            var message = message(size);
            var parts = MessageSplitter.split(message);
            Optional<byte[]> joined = Optional.empty();
            for (int i = 0; i < parts.size(); i++) {
                assertTrue(parts.get(i).length <= MessageSplitter.PART);
                joined = joiner.add(parts.get(i));
                assertEquals(i == parts.size() - 1, joined.isPresent(), size + " bytes, part " + i);
            }
            assertArrayEquals(message, joined.orElseThrow());
        }
    }

    @Test
    void refusesAMessageThatNeverEnds() {
        var part = message(MessageSplitter.PART);
        part[0] = MessageSplitter.MORE;
        assertThrows(IllegalArgumentException.class, () -> {
            for (int i = 0; i < 100; i++) joiner.add(part);
        });
        assertThrows(IllegalArgumentException.class, () -> joiner.add(new byte[0]));
    }
}
