package io.github.asdru22.fridium.net.rtc;

import dev.onvoid.webrtc.CreateSessionDescriptionObserver;
import dev.onvoid.webrtc.PeerConnectionObserver;
import dev.onvoid.webrtc.RTCAnswerOptions;
import dev.onvoid.webrtc.RTCCandidatePairChangeEvent;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCDataChannel;
import dev.onvoid.webrtc.RTCDataChannelBuffer;
import dev.onvoid.webrtc.RTCDataChannelInit;
import dev.onvoid.webrtc.RTCDataChannelObserver;
import dev.onvoid.webrtc.RTCDataChannelState;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCOfferOptions;
import dev.onvoid.webrtc.RTCPeerConnection;
import dev.onvoid.webrtc.RTCPeerConnectionState;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;
import dev.onvoid.webrtc.SetSessionDescriptionObserver;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.net.Fleeting;
import io.github.asdru22.fridium.net.Link;
import io.github.asdru22.fridium.net.LinkListener;
import io.github.asdru22.fridium.net.Milestone;
import io.github.asdru22.fridium.net.Network;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The connection to one other player's computer, encrypted end to end. The guest {@link #offer}s, both ends pass on
 * each other's {@link Signal}s until they reach each other, and from then on it is a {@link Link}.
 * <p>
 * It has two channels. One keeps every message and their order. {@link Fleeting} messages go over the other, which
 * sends each once and at once: over the first, one lost packet would hold up every message behind it for as long as
 * asking for it again takes. The {@link FleetingGate} puts them back in their place.
 * <p>
 * {@link #send} and {@link #close} may be called from any thread, everything else from the {@link RtcEngine}'s only.
 */
final class RtcPeer implements Link {
    /**
     * Both ends open the two channels under these numbers, so neither has to wait for the other to announce them.
     */
    private static final int KEEPING = 0, FLEETING = 1;
    /**
     * Bytes before a fleeting message: its number, and the milestones sent before it.
     */
    private static final int STAMP = 2 * Integer.BYTES;
    /**
     * Bytes waiting to go out past which a fleeting message is left out: the line is slower than the game, and what is
     * sent now would only arrive later still. A few snapshots.
     */
    private static final int FLEETING_BACKLOG = 32 * 1024;
    /**
     * Bytes waiting on the other channel past which the other end counts as gone: it has not kept up for a long while,
     * and WebRTC would close the channel at 16 MB anyway.
     */
    private static final int KEEPING_BACKLOG = 4 * 1024 * 1024;

    private final RtcEngine engine;
    private final Consumer<Signal> signals;
    private final Function<Link, LinkListener> opened;
    private final Runnable unreached;
    private final RTCPeerConnection connection;
    private final RTCDataChannel keeping, fleeting;
    /**
     * Who hears the messages; null until both channels are open.
     */
    private LinkListener listener;
    private boolean closed;

    /**
     * Addresses the other end may be reached at, kept until its description is set, before which they mean nothing;
     * null from then on.
     */
    private List<RTCIceCandidate> early = new ArrayList<>();

    private final MessageCodec incoming;
    private final MessageJoiner joiner = new MessageJoiner(Network.OBJECT_BUFFER);
    private final FleetingGate<Object> gate = new FleetingGate<>(message -> listener.received(message));

    /**
     * What sending needs, guarded by itself.
     */
    private final Object outgoing = new Object();
    private final MessageCodec encoder = new MessageCodec(Object.class);
    private int fleetingSent, milestonesSent;

    /**
     * A connection not made yet. What the other end must be told goes to {@code signals}; once it is open, it goes to
     * {@code opened}, which answers with who hears it, or, if the two ends cannot reach each other, {@code unreached}
     * runs. It hangs up on an end that sends anything but {@code accepted} messages.
     */
    RtcPeer(RtcEngine engine, RTCConfiguration configuration, Class<?> accepted, Consumer<Signal> signals,
            Function<Link, LinkListener> opened, Runnable unreached) {
        this.engine = engine;
        this.incoming = new MessageCodec(accepted);
        this.signals = signals;
        this.opened = opened;
        this.unreached = unreached;
        connection = engine.connection(configuration, new PeerConnectionObserver() {
            @Override
            public void onIceCandidate(RTCIceCandidate candidate) {
                engine.run(() -> signal(new Candidate(candidate)));
            }

            @Override
            public void onConnectionChange(RTCPeerConnectionState state) {
                // A lost connection may come back for a while; only then does WebRTC give up on it.
                if (state == RTCPeerConnectionState.FAILED) engine.run(RtcPeer.this::shut);
            }

            @Override
            public void onSelectedCandidatePairChanged(RTCCandidatePairChangeEvent event) {
                Log.info("WebRTC", "Connected as " + type(event.getLocal()) + " to " + type(event.getRemote()));
            }
        });
        var once = new RTCDataChannelInit();
        once.ordered = false;
        once.maxRetransmits = 0;
        keeping = channel("keeping", KEEPING, new RTCDataChannelInit(), this::kept);
        fleeting = channel("fleeting", FLEETING, once, this::flown);
    }

    /**
     * How a candidate is reached: {@code host} and {@code srflx} directly, {@code relay} through TURN. Its address stays
     * out of the log.
     */
    private static String type(RTCIceCandidate candidate) {
        var words = List.of(candidate.sdp.split(" "));
        int at = words.indexOf("typ");
        return at < 0 || at + 1 == words.size() ? "?" : words.get(at + 1);
    }

    private RTCDataChannel channel(String name, int number, RTCDataChannelInit init, Consumer<byte[]> received) {
        init.negotiated = true;
        init.id = number;
        var channel = connection.createDataChannel(name, init);
        channel.registerObserver(new RTCDataChannelObserver() {
            @Override
            public void onBufferedAmountChange(long sent) {
            }

            @Override
            public void onStateChange() {
                engine.run(RtcPeer.this::check);
            }

            @Override
            public void onMessage(RTCDataChannelBuffer buffer) {
                // Copied, as the library takes the buffer back once this returns.
                var bytes = new byte[buffer.data.remaining()];
                buffer.data.get(bytes);
                engine.run(() -> receive(received, bytes));
            }
        });
        return channel;
    }

    /**
     * Tells the other end it may connect. The guest's end does, once.
     */
    void offer() {
        connection.createOffer(new RTCOfferOptions(), new Describing());
    }

    /**
     * The other end described itself.
     */
    void described(RTCSessionDescription description) {
        if (closed) return;
        connection.setRemoteDescription(description, new Setting(() -> {
            for (var candidate : early) connection.addIceCandidate(candidate);
            early = null;
            if (description.sdpType == RTCSdpType.OFFER)
                connection.createAnswer(new RTCAnswerOptions(), new Describing());
        }));
    }

    /**
     * The other end may be reached at {@code candidate}.
     */
    void reachableAt(RTCIceCandidate candidate) {
        if (closed) return;
        if (early != null) early.add(candidate);
        else connection.addIceCandidate(candidate);
    }

    private void signal(Signal signal) {
        if (!closed) signals.accept(signal);
    }

    /**
     * Whether the two ends reached each other, even if they lost each other since.
     */
    boolean opened() {
        return listener != null;
    }

    boolean closed() {
        return closed;
    }

    /**
     * A channel opened or closed.
     */
    private void check() {
        if (closed) return;
        var states = List.of(keeping.getState(), fleeting.getState());
        if (states.contains(RTCDataChannelState.CLOSING) || states.contains(RTCDataChannelState.CLOSED)) shut();
        else if (listener == null && states.stream().allMatch(state -> state == RTCDataChannelState.OPEN))
            listener = opened.apply(this);
    }

    private void receive(Consumer<byte[]> channel, byte[] bytes) {
        if (closed) return;
        // The channels are open, but the event that says so may still be on its way.
        if (listener == null) check();
        if (listener == null) return;
        try {
            channel.accept(bytes);
        } catch (RuntimeException | OutOfMemoryError e) {
            Log.error("WebRTC", "Unreadable message, hanging up", e);
            shut();
        }
    }

    /**
     * Part of a message came over the keeping channel.
     */
    private void kept(byte[] part) {
        joiner.add(part).ifPresent(bytes -> {
            var message = incoming.decode(bytes, 0);
            listener.received(message);
            if (message instanceof Milestone) gate.milestone();
        });
    }

    /**
     * A message came over the fleeting channel.
     */
    private void flown(byte[] bytes) {
        var stamp = ByteBuffer.wrap(bytes);
        gate.add(stamp.getInt(), stamp.getInt(), incoming.decode(bytes, STAMP));
    }

    @Override
    public void send(Object message) {
        synchronized (outgoing) {
            try {
                if (message instanceof Fleeting) sendOnce(message);
                else sendKeeping(message);
            } catch (IllegalStateException e) {
                // Closed: it goes nowhere.
            }
        }
    }

    private void sendOnce(Object message) {
        if (fleeting.getBufferedAmount() > FLEETING_BACKLOG) return;
        var bytes = encoder.encode(message);
        var stamped = ByteBuffer.allocate(STAMP + bytes.length);
        stamped.putInt(fleetingSent++).putInt(milestonesSent).put(bytes);
        put(fleeting, stamped.array());
    }

    private void sendKeeping(Object message) {
        if (keeping.getBufferedAmount() > KEEPING_BACKLOG) {
            Log.info("WebRTC", "The other end does not keep up, hanging up");
            close();
            return;
        }
        for (var part : MessageSplitter.split(encoder.encode(message))) put(keeping, part);
        if (message instanceof Milestone) milestonesSent++;
    }

    private static void put(RTCDataChannel channel, byte[] bytes) {
        channel.sendAsync(new RTCDataChannelBuffer(ByteBuffer.wrap(bytes), true));
    }

    @Override
    public void close() {
        engine.run(this::shut);
    }

    /**
     * Hangs up, and says so to the listener. On the engine's thread only.
     */
    void shut() {
        if (closed) return;
        closed = true;
        keeping.dispose();
        fleeting.dispose();
        connection.close();
        if (listener != null) listener.closed();
        else unreached.run();
    }

    private void failed(String what, String error) {
        Log.error("WebRTC", what + " failed: " + error, null);
        shut();
    }

    /**
     * Sends this end's description to the other one, then goes by it. Sent first, as going by it starts finding
     * candidates, which mean nothing without it.
     */
    private final class Describing implements CreateSessionDescriptionObserver {
        @Override
        public void onSuccess(RTCSessionDescription description) {
            engine.run(() -> {
                if (closed) return;
                signal(new Description(description));
                connection.setLocalDescription(description, new Setting(() -> {
                }));
            });
        }

        @Override
        public void onFailure(String error) {
            engine.run(() -> failed("Describing this end", error));
        }
    }

    /**
     * Goes on with {@code next} once a description is set.
     */
    private final class Setting implements SetSessionDescriptionObserver {
        private final Runnable next;

        Setting(Runnable next) {
            this.next = next;
        }

        @Override
        public void onSuccess() {
            engine.run(() -> {
                if (!closed) next.run();
            });
        }

        @Override
        public void onFailure(String error) {
            engine.run(() -> failed("Setting a description", error));
        }
    }
}
