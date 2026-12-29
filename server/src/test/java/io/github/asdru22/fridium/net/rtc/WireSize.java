package io.github.asdru22.fridium.net.rtc;

/**
 * How big messages are over WebRTC, for tests outside this package.
 */
public final class WireSize {
    /**
     * Bytes a message is split into parts of, and so many snapshots a second fit in one part each.
     */
    public static final int PART = MessageSplitter.PART;
    private static final MessageCodec CODEC = new MessageCodec(Object.class);

    private WireSize() {
    }

    /**
     * Bytes {@code message} takes, as {@link MessageCodec} writes it.
     */
    public static synchronized int of(Object message) {
        return CODEC.encode(message).length;
    }
}
