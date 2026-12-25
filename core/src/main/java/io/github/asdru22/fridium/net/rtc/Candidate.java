package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;
import dev.onvoid.webrtc.RTCIceCandidate;

/**
 * One address the sender may be reached at. Several follow a {@link Description} as they are found.
 */
record Candidate(RTCIceCandidate candidate) implements Signal {
    static final String KIND = "candidate";

    static Candidate read(JsonValue json) {
        return new Candidate(new RTCIceCandidate(json.getString("mid"), json.getInt("line"), json.getString("sdp")));
    }

    @Override
    public JsonValue write() {
        var json = new JsonValue(JsonValue.ValueType.object);
        json.addChild("kind", new JsonValue(KIND));
        json.addChild("sdp", new JsonValue(candidate.sdp));
        json.addChild("mid", new JsonValue(candidate.sdpMid));
        json.addChild("line", new JsonValue(candidate.sdpMLineIndex));
        return json;
    }

    @Override
    public void tell(RtcPeer peer) {
        peer.reachableAt(candidate);
    }
}
