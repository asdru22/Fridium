package io.github.asdru22.fridium.net.rtc;

import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class MessageCodecTest {
    @Test
    void aMessageComesBackAsItWasFromBehindAStamp() {
        var snapshot = new Protocol.Snapshot();
        snapshot.tick = 42;
        var entity = new Protocol.EntityState();
        entity.id = 7;
        entity.kind = NetKind.COIN;
        entity.f = 1.5f;
        entity.effects = new String[]{"burn"};
        snapshot.entities = new Protocol.EntityState[]{entity};
        var codec = new MessageCodec();

        var bytes = codec.encode(snapshot);
        var stamped = new byte[bytes.length + 8];
        System.arraycopy(bytes, 0, stamped, 8, bytes.length);
        var read = (Protocol.Snapshot) new MessageCodec().decode(stamped, 8);

        assertEquals(42, read.tick);
        assertEquals(7, read.entities[0].id);
        assertEquals(NetKind.COIN, read.entities[0].kind);
        assertEquals(1.5f, read.entities[0].f);
        assertArrayEquals(entity.effects, read.entities[0].effects);
        assertNull(read.entities[0].look);
    }

    @Test
    void nonsenseIsRefused() {
        var bytes = new byte[40];
        Arrays.fill(bytes, (byte) 0x7F);
        assertThrows(RuntimeException.class, () -> new MessageCodec().decode(bytes, 0));
    }
}
