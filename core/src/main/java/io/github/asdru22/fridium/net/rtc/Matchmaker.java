package io.github.asdru22.fridium.net.rtc;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Where the matchmaker is: the small server that lets two players who know the same {@link
 * io.github.asdru22.fridium.net.RoomCode} find each other. It never sees the game, nor who plays it: names and device
 * ids go only over the connection it helps to make. Its code is in {@code matchmaker/}, how to run it in
 * {@code docs/matchmaker.md}.
 */
public final class Matchmaker {
    /**
     * Address of the matchmaker every copy of the game uses, such as {@code https://fridium-matchmaker.NAME.workers.dev}:
     * put it here once it is deployed. Empty means playing online is not set up.
     */
    private static final String DEPLOYED = "https://fridium-matchmaker.asdru.workers.dev";
    private static final Duration PATIENCE = Duration.ofSeconds(8);

    private final String address;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(PATIENCE).build();

    /**
     * The one at {@code address}, an {@code http(s)} or {@code ws(s)} URL.
     */
    public Matchmaker(String address) {
        this.address = address.replaceFirst("^http", "ws").replaceFirst("/+$", "");
    }

    /**
     * The one the {@code fridium.matchmaker} system property names, else the deployed one; empty if there is neither.
     */
    public static Optional<Matchmaker> standard() {
        var address = System.getProperty("fridium.matchmaker", DEPLOYED);
        return address.isBlank() ? Optional.empty() : Optional.of(new Matchmaker(address));
    }

    /**
     * Opens a room, known again by {@code key} after losing the connection; {@code code} is the one it had, empty for
     * the first time.
     */
    CompletableFuture<MatchmakerSocket> host(String key, String code, MatchmakerSocket.Listener listener) {
        return open("/host", Map.of("X-Room-Key", key, "X-Room-Code", code), listener);
    }

    /**
     * Reaches the host of the room with {@code code}.
     */
    CompletableFuture<MatchmakerSocket> join(String code, MatchmakerSocket.Listener listener) {
        return open("/join/" + code, Map.of(), listener);
    }

    private CompletableFuture<MatchmakerSocket> open(String path, Map<String, String> headers,
                                                     MatchmakerSocket.Listener listener) {
        var builder = http.newWebSocketBuilder().connectTimeout(PATIENCE);
        headers.forEach(builder::header);
        return MatchmakerSocket.open(receiver -> builder.buildAsync(URI.create(address + path), receiver), listener);
    }
}
