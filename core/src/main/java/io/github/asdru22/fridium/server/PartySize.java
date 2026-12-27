package io.github.asdru22.fridium.server;

/**
 * How many players a session's fights are made for: {@link Matches} counts them as the party leaves the lobby, dead ones
 * too, and the number then stays, so neither a death nor a player leaving makes a fight easier.
 *
 * @param players from 1 to {@link Room#MAX_PLAYERS}
 */
record PartySize(int players) {
    /**
     * What the health of mobs is multiplied by with 1, 2, 3 and 4 players. Their number and damage stay the same.
     * Declared before {@link #SOLO}, whose constructor reads it.
     */
    private static final double[] MOB_HEALTH = {1, 1.2, 1.35, 1.5};
    static final PartySize SOLO = new PartySize(1);

    PartySize {
        if (players < 1 || players > MOB_HEALTH.length) throw new IllegalArgumentException(players + " players");
    }

    /**
     * What the health of every mob is multiplied by.
     */
    double mobHealth() {
        return MOB_HEALTH[players - 1];
    }

    /**
     * Whether mobs use every {@link io.github.asdru22.fridium.content.enemies.MobAbility}: some take two to answer, the
     * others they use against one player too.
     */
    boolean mobAbilities() {
        return players >= 2;
    }
}
