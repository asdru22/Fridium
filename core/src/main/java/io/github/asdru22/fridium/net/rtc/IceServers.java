package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCIceServer;
import dev.onvoid.webrtc.RTCIceTransportPolicy;

import java.util.List;

/**
 * The servers that help two players reach each other, as the matchmaker lists them: STUN tells each its public address,
 * TURN, if there is one, relays between those whose networks let nothing else through.
 */
final class IceServers {
    /**
     * With {@code -Dfridium.relay} on both ends, only the relay is used: the way to try TURN between two computers that
     * could connect without it.
     */
    private static final boolean RELAY_ONLY = System.getProperty("fridium.relay") != null;

    private IceServers() {
    }

    static RTCConfiguration read(JsonValue servers) {
        var configuration = new RTCConfiguration();
        for (var json = servers.child; json != null; json = json.next) {
            var server = new RTCIceServer();
            server.urls.addAll(List.of(json.get("urls").asStringArray()));
            server.username = json.getString("username", "");
            server.password = json.getString("credential", "");
            configuration.iceServers.add(server);
        }
        if (RELAY_ONLY) configuration.iceTransportPolicy = RTCIceTransportPolicy.RELAY;
        return configuration;
    }
}
