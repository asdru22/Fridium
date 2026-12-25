package io.github.asdru22.fridium.client.discovery;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.net.Protocol;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Looks for a game hosted on this computer, over and over until disposed, on a thread of its own: how a second copy of
 * the game open on one computer finds the first, for testing. There is one at most, as they would share a port.
 */
public final class LocalGame implements Disposable {
    /**
     * Milliseconds between two looks.
     */
    private static final long PAUSE = 2000;

    /**
     * Asks once; may take a while.
     */
    private final Supplier<Optional<Protocol.GameInfo>> probe;
    private final Thread searching = new Thread(this::run, "Local game finder");
    private volatile Protocol.GameInfo info;

    public LocalGame(Supplier<Optional<Protocol.GameInfo>> probe) {
        this.probe = probe;
        searching.setDaemon(true);
    }

    /**
     * Starts looking. Call once.
     */
    public void start() {
        searching.start();
    }

    /**
     * What the game says of itself, if one answers now.
     */
    public Optional<Protocol.GameInfo> info() {
        return Optional.ofNullable(info);
    }

    private void run() {
        try {
            while (true) {
                look();
                Thread.sleep(PAUSE);
            }
        } catch (InterruptedException e) {
            // Disposed.
        }
    }

    void look() {
        info = probe.get().orElse(null);
    }

    @Override
    public void dispose() {
        searching.interrupt();
    }
}
