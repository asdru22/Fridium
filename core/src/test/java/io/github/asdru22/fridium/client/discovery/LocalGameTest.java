package io.github.asdru22.fridium.client.discovery;

import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class LocalGameTest {
    @Test
    void findsAGameAndForgetsItOnceGone() {
        var hosted = new AtomicReference<Protocol.GameInfo>();
        var local = new LocalGame(() -> Optional.ofNullable(hosted.get()));
        local.look();
        assertTrue(local.info().isEmpty());

        var info = new Protocol.GameInfo();
        hosted.set(info);
        local.look();
        assertSame(info, local.info().orElseThrow());

        hosted.set(null);
        local.look();
        assertTrue(local.info().isEmpty());
    }
}
