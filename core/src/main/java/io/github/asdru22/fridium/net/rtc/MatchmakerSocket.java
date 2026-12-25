package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An open WebSocket to the matchmaker, carrying one JSON object per message. Any thread may use it.
 */
final class MatchmakerSocket {
    /**
     * Seconds {@link #close} waits for its goodbye to go out.
     */
    private static final int GOODBYE = 1;
    /**
     * Characters of a message; the matchmaker sends none longer than it takes, but for the servers it lists.
     */
    private static final int LIMIT = 64 * 1024;

    /**
     * Hears the matchmaker, on threads of its own.
     */
    interface Listener {
        /**
         * {@code message} came over {@code socket}.
         */
        void message(MatchmakerSocket socket, JsonValue message);

        /**
         * The connection ended, unless this end closed it.
         */
        void ended();
    }

    private final WebSocket socket;
    /**
     * The last send, as a WebSocket takes one at a time. Guarded by this.
     */
    private CompletableFuture<?> sending = CompletableFuture.completedFuture(null);
    private volatile long heard;

    private MatchmakerSocket(WebSocket socket, Receiver receiver) {
        this.socket = socket;
        heard = System.nanoTime();
        receiver.owner = this;
        // Only now, so no message comes before there is a socket to answer on.
        socket.request(1);
    }

    /**
     * Opens a socket with {@code builder}, which connects the listener it is given; fails as that does.
     */
    static CompletableFuture<MatchmakerSocket> open(Function<WebSocket.Listener, CompletableFuture<WebSocket>> builder,
                                                    Listener listener) {
        var receiver = new Receiver(listener);
        return builder.apply(receiver).thenApply(socket -> new MatchmakerSocket(socket, receiver));
    }

    void send(JsonValue message) {
        var text = message.toJson(JsonWriter.OutputType.json);
        then(() -> socket.sendText(text, true));
    }

    /**
     * Asks for a sign of life, which {@link #silence} then shows.
     */
    void ping() {
        then(() -> socket.sendPing(ByteBuffer.allocate(0)));
    }

    /**
     * Seconds since the matchmaker last said anything.
     */
    long silence() {
        return TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - heard);
    }

    private synchronized void then(Supplier<CompletableFuture<WebSocket>> next) {
        // A failed send ends the socket, which its listener hears.
        sending = sending.handle((done, failure) -> null).thenCompose(ready -> next.get());
    }

    /**
     * Says goodbye, so the matchmaker knows this end left rather than lost its connection, and waits for that to go out.
     */
    void close() {
        then(() -> socket.sendClose(WebSocket.NORMAL_CLOSURE, ""));
        CompletableFuture<?> goodbye;
        synchronized (this) {
            goodbye = sending;
        }
        try {
            goodbye.get(GOODBYE, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            // It finds out by itself.
        }
        socket.abort();
    }

    /**
     * Drops the connection without a goodbye.
     */
    void abort() {
        socket.abort();
    }

    /**
     * Puts the pieces the JDK hands over back together.
     */
    private static final class Receiver implements WebSocket.Listener {
        private final Listener listener;
        private final StringBuilder text = new StringBuilder();
        private volatile MatchmakerSocket owner;

        Receiver(Listener listener) {
            this.listener = listener;
        }

        private void heard() {
            owner.heard = System.nanoTime();
        }

        @Override
        public void onOpen(WebSocket socket) {
            // The default asks for the first message.
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            heard();
            text.append(data);
            if (text.length() > LIMIT) {
                socket.abort();
                listener.ended();
                return null;
            }
            if (last) {
                var whole = text.toString();
                text.setLength(0);
                listener.message(owner, new JsonReader().parse(whole));
            }
            socket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onPong(WebSocket socket, ByteBuffer data) {
            heard();
            socket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int code, String reason) {
            listener.ended();
            return null;
        }

        @Override
        public void onError(WebSocket socket, Throwable error) {
            listener.ended();
        }
    }
}
