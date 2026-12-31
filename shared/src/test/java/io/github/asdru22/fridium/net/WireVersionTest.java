package io.github.asdru22.fridium.net;

import com.esotericsoftware.kryo.Kryo;
import org.junit.jupiter.api.Test;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.progression.HeroClass;

import static org.junit.jupiter.api.Assertions.*;

class WireVersionTest {
    private static int of(Class<?>... types) {
        var kryo = new Kryo();
        for (var type : types) kryo.register(type);
        return WireVersion.of(kryo);
    }

    @Test
    void theSameMessagesHaveTheSameVersion() {
        assertEquals(of(Protocol.Join.class, HeroClass.class), of(Protocol.Join.class, HeroClass.class));
    }

    @Test
    void anotherOrderOrAnotherMessageIsAnotherVersion() {
        int version = of(Protocol.Join.class, HeroClass.class);
        assertNotEquals(version, of(HeroClass.class, Protocol.Join.class));
        assertNotEquals(version, of(Protocol.Join.class));
        assertNotEquals(version, of(Protocol.Join.class, HeroClass.class, NetKind.class));
    }

    @Test
    void aChangedTileIsAMessageOfThisVersion() {
        var kryo = new Kryo();
        Network.register(kryo);
        assertEquals(Protocol.TileChanged.class, kryo.getRegistration(Protocol.TileChanged.class).getType());
        assertNotEquals(of(Protocol.TileChanged.class), of(), "counts");
    }

    @Test
    void propsAreMessagesOfThisVersion() {
        var kryo = new Kryo();
        Network.register(kryo);
        for (var type : new Class<?>[]{Protocol.PropState.class, Protocol.PropGone.class}) {
            assertEquals(type, kryo.getRegistration(type).getType());
            assertNotEquals(of(type), of(), "counts");
        }
    }
}
