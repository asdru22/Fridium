package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.JoinFailure;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.strings.Txt;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.http.WebSocketHandshakeException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;

/**
 * Joins the game whose host was given a {@link io.github.asdru22.fridium.net.RoomCode}, over the internet: finds it
 * through the {@link Matchmaker}, then connects to it directly.
 */
public final class RtcConnector implements Connector {
    /**
     * Seconds the matchmaker may take to answer, and then the host to be reached.
     */
    private static final int ANSWER = 10, REACH = 25;
    /**
     * What the matchmaker's refusals mean, by HTTP status; any other is taken for its being out of order.
     */
    private static final Map<Integer, Txt> REFUSALS = Map.of(
        404, Txt.JOIN_NO_ROOM,
        429, Txt.JOIN_TOO_MANY_TRIES,
        503, Txt.JOIN_BUSY);

    private final Matchmaker matchmaker;
    private final String code;

    public RtcConnector(Matchmaker matchmaker, String code) {
        this.matchmaker = matchmaker;
        this.code = code;
    }

    @Override
    public float interpolationDelay() {
        return Network.REMOTE_DELAY;
    }

    @Override
    public Link connect(LinkListener listener) throws IOException {
        var attempt = new Attempt(listener);
        try {
            attempt.find();
            attempt.reached.get(REACH, TimeUnit.SECONDS);
            return attempt;
        } catch (JoinFailure e) {
            attempt.close();
            throw e;
        } catch (ExecutionException | TimeoutException e) {
            attempt.close();
            throw new JoinFailure(Txt.JOIN_NOT_REACHED, e);
        } catch (InterruptedException e) {
            attempt.close();
            throw new InterruptedIOException("Gave up joining");
        }
    }

    /**
     * One try to reach the host, and, if that works, the connection to it.
     */
    private final class Attempt implements Link, MatchmakerSocket.Listener {
        private final RtcEngine engine = new RtcEngine();
        private final LinkListener listener;
        /**
         * Done once the host is reached, or failed.
         */
        final CompletableFuture<Void> reached = new CompletableFuture<>();
        private final Map<String, BiConsumer<MatchmakerSocket, JsonValue>> messages = Map.of(
            "welcome", this::welcomed,
            "signal", this::signalled);
        /**
         * Null until the matchmaker answered.
         */
        private volatile MatchmakerSocket socket;
        /**
         * Null until the matchmaker's welcome, which always comes first. Set on the engine's thread.
         */
        private volatile RtcPeer peer;

        Attempt(LinkListener listener) {
            this.listener = listener;
        }

        /**
         * Reaches the matchmaker; the rest follows from what it says.
         */
        void find() throws JoinFailure, InterruptedException {
            // Meanwhile, as loading the library takes a while.
            engine.run(engine::load);
            var opening = matchmaker.join(code, this);
            try {
                socket = opening.get(ANSWER, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                throw new JoinFailure(e.getCause() instanceof WebSocketHandshakeException refusal
                    ? REFUSALS.getOrDefault(refusal.getResponse().statusCode(), Txt.JOIN_NO_MATCHMAKER)
                    : Txt.JOIN_NO_MATCHMAKER, e);
            } catch (TimeoutException e) {
                throw new JoinFailure(Txt.JOIN_NO_MATCHMAKER, e);
            } finally {
                // One that opens after all is not wanted any more.
                if (socket == null) opening.thenAccept(MatchmakerSocket::abort);
            }
        }

        @Override
        public void message(MatchmakerSocket socket, JsonValue message) {
            var handler = messages.get(message.getString("type"));
            if (handler != null) engine.run(() -> handler.accept(socket, message));
        }

        private void welcomed(MatchmakerSocket socket, JsonValue message) {
            peer = new RtcPeer(engine, IceServers.read(message.get("iceServers")), Object.class, signal -> {
                var envelope = new JsonValue(JsonValue.ValueType.object);
                envelope.addChild("signal", signal.write());
                socket.send(envelope);
            }, link -> {
                reached.complete(null);
                // Its work is done. Not here, as saying goodbye takes a moment.
                CompletableFuture.runAsync(socket::close);
                return listener;
            }, this::unreached);
            peer.offer();
        }

        private void signalled(MatchmakerSocket socket, JsonValue message) {
            Signal.read(message.get("signal")).tell(peer);
        }

        /**
         * The matchmaker hung up: too early, unless the host is reached.
         */
        @Override
        public void ended() {
            unreached();
        }

        private void unreached() {
            reached.completeExceptionally(new IOException("The host was not reached"));
        }

        @Override
        public void send(Object message) {
            peer.send(message);
        }

        @Override
        public void close() {
            engine.close(() -> {
                if (peer != null) peer.shut();
            });
            if (socket != null) socket.close();
        }
    }
}
