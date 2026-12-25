package io.github.asdru22.fridium.client;

import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.net.Connector;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Joining a game on a thread of its own, as reaching a host may take many seconds, in which the screen must go on
 * drawing and let the player give up.
 */
public final class JoinAttempt implements Disposable {
    private final CompletableFuture<Session> result = new CompletableFuture<>();
    private final Thread joining;
    /**
     * Whether the session is someone else's now. Only the render thread asks.
     */
    private boolean taken;

    /**
     * Starts joining the game {@code connector} reaches.
     */
    public JoinAttempt(Connector connector) {
        joining = new Thread(() -> join(connector), "Joining");
        joining.setDaemon(true);
        joining.start();
    }

    private void join(Connector connector) {
        try {
            var session = Session.join(connector);
            // The player gave up just now.
            if (!result.complete(session)) session.dispose();
        } catch (IOException | RuntimeException | LinkageError e) {
            result.completeExceptionally(e);
        }
    }

    /**
     * Whether it worked or failed, which {@link #take} then tells.
     */
    public boolean done() {
        return result.isDone();
    }

    /**
     * The session, now the caller's to dispose, once {@link #done}.
     *
     * @throws IOException why the game could not be joined
     */
    public Session take() throws IOException {
        try {
            var session = result.join();
            taken = true;
            return session;
        } catch (CompletionException e) {
            throw e.getCause() instanceof IOException failure ? failure : new IOException(e.getCause());
        }
    }

    /**
     * Gives up, or leaves the game nobody {@linkplain #take took}.
     */
    @Override
    public void dispose() {
        if (result.cancel(false)) joining.interrupt();
        else if (!taken && !result.isCompletedExceptionally()) result.join().dispose();
    }
}
