package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.net.Acceptor;
import io.github.asdru22.fridium.net.FromClient;
import io.github.asdru22.fridium.net.Invite;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.strings.Txt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Lets in friends over the internet, who know the room's code: the {@link Matchmaker} gives the code, and passes on
 * what each friend's computer and this one must tell each other to connect. Stays in touch with it for as long as the
 * game is open, so a player who was cut off can join again with the same code. Without the matchmaker the game goes on
 * for those already in it, and this keeps trying to reach it.
 */
public final class RtcAcceptor implements Acceptor {
    /**
     * Milliseconds before trying to reach the matchmaker again: at first, and at most, doubling in between.
     */
    private static final long RETRY = 2_000, MAX_RETRY = 30_000;
    /**
     * Milliseconds between signs of life asked of the matchmaker, and seconds without any past which it counts as lost.
     */
    private static final long PING = 25_000, SILENCE = 60;
    /**
     * Milliseconds a friend has to connect, once the matchmaker announced it.
     */
    private static final long REACH = 30_000;

    private final Matchmaker matchmaker;
    private final RtcEngine engine = new RtcEngine();
    /**
     * Shows the matchmaker that this is the host the code belongs to.
     */
    private final String key = UUID.randomUUID().toString();
    private final Map<String, HostMessage> messages = Map.of(
        "room", this::named,
        "guest", this::expect,
        "signal", this::signalled,
        "left", this::left);

    private volatile Invite invite = Invite.none(Txt.ROOM_CODE_WAIT);
    private volatile boolean closed;

    // From here on only the engine's thread.
    private Function<Link, LinkListener> arrived;
    /**
     * Empty until the first room.
     */
    private String code = "";
    /**
     * Null while the matchmaker is out of reach. Set before its first message is, so its silence is noticed even then.
     */
    private MatchmakerSocket socket;
    /**
     * The current stay in touch with the matchmaker; what an earlier one still says of its end is old news.
     */
    private Visit visit;
    private long retry = RETRY;
    /**
     * Friends in touch with the matchmaker, by the id it gave them.
     */
    private final Map<String, RtcPeer> connecting = new HashMap<>();
    /**
     * Every connection that may still be open.
     */
    private final List<RtcPeer> peers = new ArrayList<>();

    public RtcAcceptor(Matchmaker matchmaker) {
        this.matchmaker = matchmaker;
    }

    /**
     * How friends may join now.
     */
    public Invite invite() {
        return invite;
    }

    @Override
    public void open(Function<Link, LinkListener> arrived) {
        engine.run(() -> {
            this.arrived = arrived;
            reach();
            // Now rather than as the first friend joins, when it would hold up the game.
            engine.load();
        });
        engine.after(PING, this::ping);
    }

    /**
     * Asks the matchmaker for the room.
     */
    private void reach() {
        var started = visit = new Visit();
        matchmaker.host(key, code, started).whenComplete((opened, failure) -> {
            if (failure != null) started.ended();
            else if (closed) opened.close();
            else engine.run(() -> {
                if (visit == started) socket = opened;
            });
        });
    }

    /**
     * The matchmaker cannot be reached, or no more: tries again in a while.
     */
    private void lost() {
        if (socket != null) socket.abort();
        socket = null;
        visit = null;
        connecting.clear();
        invite = Invite.none(Txt.ROOM_CODE_UNREACHABLE);
        engine.after(retry, this::reach);
        retry = Math.min(retry * 2, MAX_RETRY);
    }

    private void named(MatchmakerSocket socket, JsonValue message) {
        code = message.getString("code");
        retry = RETRY;
        invite = Invite.with(code);
    }

    /**
     * A friend with the code is about to connect.
     */
    private void expect(MatchmakerSocket socket, JsonValue message) {
        var guest = message.getString("guest");
        var peer = new RtcPeer(engine, IceServers.read(message.get("iceServers")), FromClient.class, signal -> {
            var envelope = new JsonValue(JsonValue.ValueType.object);
            envelope.addChild("guest", new JsonValue(guest));
            envelope.addChild("signal", signal.write());
            socket.send(envelope);
        }, arrived, () -> Log.info("WebRTC", "A player with the code could not be reached"));
        peers.removeIf(RtcPeer::closed);
        peers.add(peer);
        connecting.put(guest, peer);
        engine.after(REACH, () -> {
            if (!peer.opened()) peer.shut();
        });
    }

    private void signalled(MatchmakerSocket socket, JsonValue message) {
        var peer = connecting.get(message.getString("guest"));
        if (peer != null) Signal.read(message.get("signal")).tell(peer);
    }

    /**
     * A friend needs the matchmaker no more, usually as it is connected; if not, its time to connect runs out.
     */
    private void left(MatchmakerSocket socket, JsonValue message) {
        connecting.remove(message.getString("guest"));
    }

    private void ping() {
        engine.after(PING, this::ping);
        if (socket == null) return;
        if (socket.silence() > SILENCE) lost();
        else socket.ping();
    }

    @Override
    public void close() {
        closed = true;
        engine.close(() -> {
            peers.forEach(RtcPeer::shut);
            if (socket != null) socket.close();
        });
    }

    /**
     * One connection to the matchmaker, from asking for it until it ends.
     */
    private final class Visit implements MatchmakerSocket.Listener {
        @Override
        public void message(MatchmakerSocket socket, JsonValue message) {
            var handler = messages.get(message.getString("type"));
            if (handler != null) engine.run(() -> handler.accept(socket, message));
        }

        @Override
        public void ended() {
            engine.run(() -> {
                if (visit == this) lost();
            });
        }
    }

    /**
     * What one kind of message from the matchmaker does.
     */
    private interface HostMessage {
        void accept(MatchmakerSocket socket, JsonValue message);
    }
}
