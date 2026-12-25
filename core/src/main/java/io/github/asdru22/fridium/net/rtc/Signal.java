package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;

import java.util.Map;
import java.util.function.Function;

/**
 * One thing two players must tell each other, through the matchmaker, before they have a connection of their own. The
 * matchmaker passes on nothing else ({@code matchmaker/src/signals.ts}).
 */
interface Signal {
    Map<String, Function<JsonValue, Signal>> KINDS = Map.of(
        Description.KIND, Description::read,
        Candidate.KIND, Candidate::read);

    /**
     * @throws IllegalArgumentException if {@code json} is no signal
     */
    static Signal read(JsonValue json) {
        var kind = KINDS.get(json.getString("kind"));
        if (kind == null) throw new IllegalArgumentException("Unknown signal " + json.getString("kind"));
        return kind.apply(json);
    }

    JsonValue write();

    /**
     * The other end said this: tells {@code peer}, the connection to it.
     */
    void tell(RtcPeer peer);
}
