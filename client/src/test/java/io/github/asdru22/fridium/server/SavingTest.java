package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.net.kryo.KryoAcceptor;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.FileSaveStore;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a started game does when its save cannot be written, and when a client sends what no file can hold.
 */
class SavingTest {
    private final GameClient client = new GameClient(new KryoConnector());
    private GameServer server;
    @TempDir
    Path folder;

    @AfterEach
    void stop() {
        client.dispose();
        server.dispose();
    }

    /**
     * Starts a game kept in {@code saves}, hosted by a player whose client says its computer is {@code device}.
     */
    private void play(SaveStore saves, String device) throws IOException, InterruptedException {
        server = GameServer.fresh(List.of(new KryoAcceptor()), Level.testRoom(), null, 1, null,
            new RoomCatalog(List.of(request -> Optional.empty())), saves);
        server.start();
        client.connect();
        var join = new Protocol.Join();
        join.device = device;
        join.name = "ann";
        join.version = WireVersion.CURRENT;
        client.send(join);
        var pick = new Protocol.PickHero();
        pick.hero = HeroClass.PALADIN;
        client.send(pick);
        client.send(new Protocol.StartMatch());
    }

    private <T> T next(Class<T> type) throws InterruptedException {
        for (int i = 0; i < 500; i++) {
            var message = client.poll();
            if (type.isInstance(message)) return type.cast(message);
            if (message == null) Thread.sleep(10);
        }
        throw new AssertionError("No " + type.getSimpleName());
    }

    @Test
    void aDeviceIdNoFileCanHoldStopsNoSave() throws IOException, InterruptedException {
        var saves = new FileSaveStore(folder);
        play(saves, "\uD800");
        next(Protocol.Welcome.class);
        for (int i = 0; i < 200 && saves.list().isEmpty(); i++) Thread.sleep(10);
        assertEquals(1, saves.list().size());
        assertEquals("ann", saves.list().getFirst().heroes[0].name);
    }

    @Test
    void theHostIsToldThatSavingFails() throws IOException, InterruptedException {
        play(new SaveStore() {
            @Override
            public List<GameSave> list() {
                return List.of();
            }

            @Override
            public GameSave load(String id) {
                return null;
            }

            @Override
            public void save(GameSave save) {
                throw new UncheckedIOException(new IOException("The disk is full"));
            }

            @Override
            public void delete(String id) {
            }
        }, null);
        assertEquals(Txt.SAVE_FAILED, next(Protocol.Denied.class).reason);
    }
}
