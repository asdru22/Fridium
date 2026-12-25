package io.github.asdru22.fridium.net;

import java.net.InetAddress;

/**
 * Which addresses belong to a Tailscale network: the ranges Tailscale gives its devices, 100.64.0.0/10 and
 * fd7a:115c:a1e0::/48. Traffic between them is encrypted and only comes from devices the player let in, unlike the rest
 * of the local network.
 */
public final class Tailnet {
    private static final int[] V6_PREFIX = {0xfd, 0x7a, 0x11, 0x5c, 0xa1, 0xe0};

    private Tailnet() {
    }

    public static boolean contains(InetAddress address) {
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) return bytes[0] == 100 && (bytes[1] & 0xC0) == 64;
        for (int i = 0; i < V6_PREFIX.length; i++) if ((bytes[i] & 0xFF) != V6_PREFIX[i]) return false;
        return true;
    }

    /**
     * Whether a hosted game talks to {@code address}: this computer, or one on the player's Tailscale network.
     */
    public static boolean mayJoin(InetAddress address) {
        return address.isLoopbackAddress() || contains(address);
    }
}
