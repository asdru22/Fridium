package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonValue;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;

import java.util.Locale;

/**
 * How one end wants to talk, among it the fingerprint of the key it encrypts with: the offer, or the answer to it.
 */
record Description(RTCSessionDescription description) implements Signal {
    static final String KIND = "description";

    static Description read(JsonValue json) {
        var type = RTCSdpType.valueOf(json.getString("type").toUpperCase(Locale.ROOT));
        return new Description(new RTCSessionDescription(type, json.getString("sdp")));
    }

    @Override
    public JsonValue write() {
        var json = new JsonValue(JsonValue.ValueType.object);
        json.addChild("kind", new JsonValue(KIND));
        json.addChild("type", new JsonValue(description.sdpType.name().toLowerCase(Locale.ROOT)));
        json.addChild("sdp", new JsonValue(description.sdp));
        return json;
    }

    @Override
    public void tell(RtcPeer peer) {
        peer.described(description);
    }
}
