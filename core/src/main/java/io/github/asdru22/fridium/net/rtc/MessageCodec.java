package io.github.asdru22.fridium.net.rtc;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.KryoException;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import io.github.asdru22.fridium.net.Network;

/**
 * Turns {@link io.github.asdru22.fridium.net.Protocol} messages into bytes and back. Kryo works on one message at a
 * time, so each end of each connection has its own, and none is shared between threads.
 */
final class MessageCodec {
    private final Kryo kryo = new Kryo();
    private final Output output = new Output(4 * 1024, Network.OBJECT_BUFFER);
    private final Class<?> accepted;

    /**
     * Reads only messages that are {@code accepted}, such as {@link io.github.asdru22.fridium.net.FromClient}, or any
     * with {@code Object}. Writes all.
     */
    MessageCodec(Class<?> accepted) {
        this.accepted = accepted;
        Network.register(kryo);
    }

    /**
     * @throws com.esotericsoftware.kryo.KryoException if {@code message} takes more than {@link Network#OBJECT_BUFFER}
     */
    byte[] encode(Object message) {
        output.reset();
        kryo.writeClassAndObject(output, message);
        return output.toBytes();
    }

    /**
     * @throws RuntimeException if {@code bytes} from {@code offset} on are no message of this version, or not an
     *                          accepted one
     */
    Object decode(byte[] bytes, int offset) {
        var input = new BoundedInput(bytes, offset);
        // Asked before the rest is read, as reading alone may already cost memory.
        var registration = kryo.readClass(input);
        Class<?> type = registration == null ? null : registration.getType();
        if (type == null || !accepted.isAssignableFrom(type))
            throw new KryoException("Unexpected message " + registration);
        return kryo.readObject(input, type);
    }

    /**
     * Refuses a text said to be longer than what is left of the message, which Kryo would make room for first.
     */
    private static final class BoundedInput extends Input {
        BoundedInput(byte[] bytes, int offset) {
            super(bytes, offset, bytes.length - offset);
        }

        /**
         * Kryo reads with this only the length of a text, plus one.
         */
        @Override
        public int readVarIntFlag(boolean optimizePositive) {
            int length = super.readVarIntFlag(optimizePositive);
            if (length < 0 || length - 1 > limit() - position())
                throw new KryoException("Text of " + length + " characters in a shorter message");
            return length;
        }
    }
}
