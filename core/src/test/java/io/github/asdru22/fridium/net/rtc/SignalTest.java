package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCSdpType;
import dev.onvoid.webrtc.RTCSessionDescription;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SignalTest {
    private static JsonValue sent(Signal signal) {
        return new JsonReader().parse(signal.write().toJson(JsonWriter.OutputType.json));
    }

    @Test
    void aDescriptionComesBackWithItsLineBreaks() {
        var sdp = "v=0\r\ns=-\r\na=fingerprint:sha-256 \"AB\"\r\n";
        var json = sent(new Description(new RTCSessionDescription(RTCSdpType.ANSWER, sdp)));
        assertEquals("answer", json.getString("type"));
        var read = assertInstanceOf(Description.class, Signal.read(json)).description();
        assertEquals(RTCSdpType.ANSWER, read.sdpType);
        assertEquals(sdp, read.sdp);
    }

    @Test
    void aCandidateComesBack() {
        var read = assertInstanceOf(Candidate.class,
            Signal.read(sent(new Candidate(new RTCIceCandidate("0", 3, "candidate:1 1 udp"))))).candidate();
        assertEquals("0", read.sdpMid);
        assertEquals(3, read.sdpMLineIndex);
        assertEquals("candidate:1 1 udp", read.sdp);
    }

    @Test
    void anythingElseIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Signal.read(new JsonReader().parse("{\"kind\":\"other\"}")));
        assertThrows(IllegalArgumentException.class, () -> Signal.read(new JsonReader().parse("{}")));
    }
}
