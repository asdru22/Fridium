package io.github.asdru22.fridium.client.discovery;

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TailscaleStatusTest {
    @Test
    void readsTheAddressOfEveryPeerOnline() throws UnknownHostException {
        var status = TailscaleStatus.parse("""
            {
              "Version": "1.90.0", "BackendState": "Running",
              "Self": {"HostName": "ann-pc", "TailscaleIPs": ["100.64.0.1", "fd7a:115c:a1e0::1"], "Online": true},
              "Peer": {
                "nodekey:aa": {"HostName": "bob-pc", "TailscaleIPs": ["100.64.0.2", "fd7a:115c:a1e0::2"], "Online": true},
                "nodekey:bb": {"HostName": "cat-pc", "TailscaleIPs": ["100.64.0.3"], "Online": false},
                "nodekey:cc": {"HostName": "dan-pc", "TailscaleIPs": ["fd7a:115c:a1e0::4"], "Online": true},
                "nodekey:dd": {"HostName": "odd", "TailscaleIPs": null, "Online": true}
              }
            }""");
        assertEquals(TailscaleStatus.State.ON, status.state());
        assertEquals(List.of(InetAddress.getByName("100.64.0.2"), InetAddress.getByName("fd7a:115c:a1e0::4")),
            status.peers());
    }

    @Test
    void aNetworkWithNobodyElseHasNoPeers() {
        var status = TailscaleStatus.parse("{\"BackendState\": \"Running\", \"Peer\": null}");
        assertEquals(TailscaleStatus.State.ON, status.state());
        assertTrue(status.peers().isEmpty());
    }

    @Test
    void anythingButARunningNetworkIsOff() {
        assertEquals(TailscaleStatus.OFF, TailscaleStatus.parse("{\"BackendState\": \"NeedsLogin\", \"Peer\": null}"));
        assertEquals(TailscaleStatus.OFF, TailscaleStatus.parse(""));
        assertEquals(TailscaleStatus.OFF, TailscaleStatus.parse("failed to connect to local Tailscale service"));
    }
}
