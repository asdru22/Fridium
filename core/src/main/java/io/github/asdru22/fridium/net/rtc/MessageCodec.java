package io.github.asdru22.fridium.net.rtc;

import com.esotericsoftware.kryo.Kryo;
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

    MessageCodec() {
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
     * @throws RuntimeException if {@code bytes} from {@code offset} on are no message of this version
     */
    Object decode(byte[] bytes, int offset) {
        return kryo.readClassAndObject(new Input(bytes, offset, bytes.length - offset));
    }
}
