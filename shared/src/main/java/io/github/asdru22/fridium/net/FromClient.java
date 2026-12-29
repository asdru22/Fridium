package io.github.asdru22.fridium.net;

/**
 * A {@link Protocol} message clients send to the server. The host reads no other kind from the internet
 * ({@link io.github.asdru22.fridium.net.rtc.RtcAcceptor}). These must hold no arrays: Kryo makes one as long as the
 * message says before it reads what is in it, so a few bytes could take all of the host's memory.
 */
public interface FromClient {
}
