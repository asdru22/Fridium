package io.github.asdru22.fridium.net;

/**
 * What a networked entity is, so a client knows how to draw it. The server never sends sprites, only this.
 */
public enum NetKind {
    WARRIOR, ARCHER, ORC, ARROW, ARROW_RAIN;

    /**
     * Whether a player can pick this kind to play.
     */
    public boolean hero() {
        return this == WARRIOR || this == ARCHER;
    }
}
