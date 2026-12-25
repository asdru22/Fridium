package io.github.asdru22.fridium.client.discovery;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import io.github.asdru22.fridium.net.Tailnet;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Whether this computer is on a Tailscale network, and the address of every other one on it that is online.
 */
public record TailscaleStatus(State state, List<InetAddress> peers) {
    public enum State {
        MISSING, OFF, ON
    }

    /**
     * No Tailscale on this computer.
     */
    public static final TailscaleStatus MISSING = new TailscaleStatus(State.MISSING, List.of());
    /**
     * Tailscale is installed but not connected, or not signed in.
     */
    public static final TailscaleStatus OFF = new TailscaleStatus(State.OFF, List.of());

    /**
     * Reads what {@code tailscale status --json} prints; {@link #OFF} for anything else, such as an error.
     */
    public static TailscaleStatus parse(String json) {
        JsonValue root;
        try {
            root = new JsonReader().parse(json);
        } catch (SerializationException e) {
            return OFF;
        }
        if (root == null || !root.isObject() || !"Running".equals(root.getString("BackendState", null))) return OFF;
        var peers = new ArrayList<InetAddress>();
        var all = root.get("Peer");
        if (all != null) for (var peer : all) if (peer.getBoolean("Online", false)) address(peer).ifPresent(peers::add);
        return new TailscaleStatus(State.ON, List.copyOf(peers));
    }

    /**
     * The first Tailscale address of {@code peer}; it has an IPv4 and an IPv6 one, and either reaches it.
     */
    private static Optional<InetAddress> address(JsonValue peer) {
        var ips = peer.get("TailscaleIPs");
        if (ips == null) return Optional.empty();
        for (var ip : ips) {
            try {
                var address = InetAddress.getByName(ip.asString());
                if (Tailnet.contains(address)) return Optional.of(address);
            } catch (UnknownHostException e) {
                // Try its next one.
            }
        }
        return Optional.empty();
    }
}
