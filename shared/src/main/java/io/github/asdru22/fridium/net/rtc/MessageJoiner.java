package io.github.asdru22.fridium.net.rtc;

import java.io.ByteArrayOutputStream;
import java.util.Optional;

/**
 * Puts messages back together from the parts of a {@link MessageSplitter}.
 */
final class MessageJoiner {
    private final int limit;
    private final ByteArrayOutputStream parts = new ByteArrayOutputStream();

    /**
     * Takes messages of at most {@code limit} bytes, so the other end cannot fill the memory.
     */
    MessageJoiner(int limit) {
        this.limit = limit;
    }

    /**
     * The whole message, if {@code part} was its last one.
     *
     * @throws IllegalArgumentException if {@code part} is empty, or makes the message too long
     */
    Optional<byte[]> add(byte[] part) {
        if (part.length == 0) throw new IllegalArgumentException("Empty part");
        if (parts.size() + part.length - 1 > limit) throw new IllegalArgumentException("Message over " + limit + " bytes");
        parts.write(part, 1, part.length - 1);
        if (part[0] != MessageSplitter.LAST) return Optional.empty();
        var message = parts.toByteArray();
        parts.reset();
        return Optional.of(message);
    }
}
