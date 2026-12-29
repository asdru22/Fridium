package io.github.asdru22.fridium.net.rtc;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a message into parts small enough for a data channel, which cannot send a whole level at once, and which other
 * channels would have to wait for. Each part starts with a byte that says whether more follow; the other end puts them
 * together with a {@link MessageJoiner}. Only for a channel that keeps every part, in order.
 */
final class MessageSplitter {
    static final byte LAST = 0, MORE = 1;
    /**
     * Bytes of one part, the first byte included: what every WebRTC implementation takes.
     */
    static final int PART = 16 * 1024;

    private MessageSplitter() {
    }

    static List<byte[]> split(byte[] message) {
        var parts = new ArrayList<byte[]>();
        int at = 0;
        do {
            int size = Math.min(PART - 1, message.length - at);
            var part = new byte[size + 1];
            part[0] = at + size < message.length ? MORE : LAST;
            System.arraycopy(message, at, part, 1, size);
            parts.add(part);
            at += size;
        } while (at < message.length);
        return parts;
    }
}
