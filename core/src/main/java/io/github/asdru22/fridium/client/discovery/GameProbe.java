package io.github.asdru22.fridium.client.discovery;

import io.github.asdru22.fridium.net.Protocol;

import java.net.InetAddress;
import java.util.Optional;

/**
 * Asks one computer whether it hosts a game.
 */
@FunctionalInterface
public interface GameProbe {
    /**
     * What the game hosted at {@code address} says of itself, or empty if none answers in time. Blocks meanwhile, and
     * is called on several threads at once.
     */
    Optional<Protocol.GameInfo> ask(InetAddress address);
}
