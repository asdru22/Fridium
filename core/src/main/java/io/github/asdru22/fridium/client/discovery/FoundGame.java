package io.github.asdru22.fridium.client.discovery;

import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;

import java.net.InetAddress;

/**
 * A hosted game that answered, and the address to join it at.
 */
public record FoundGame(InetAddress address, Protocol.GameInfo info) {
    /**
     * Whether its host runs the same version of the game, without which joining fails.
     */
    public boolean sameVersion() {
        return info.version == WireVersion.CURRENT;
    }
}
