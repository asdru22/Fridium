package io.github.asdru22.fridium.combat;

/**
 * Server side: hears the combat facts a game's statistics are made of, as {@link HitResolver} and {@link Healing}
 * decide them, each credited to a player by connection id ({@link Credit}). Implemented by the server's game record;
 * {@link #NONE} ignores them, for one-off resolvers in tests and places whose fights do not count, such as the lobby.
 */
public interface CombatRecord {
    /**
     * Hears nothing.
     */
    CombatRecord NONE = new CombatRecord() {
    };

    /**
     * The player of {@code connection} took {@code amount} health from something it hit.
     */
    default void damageDealt(int connection, double amount) {
    }

    /**
     * The hero of {@code connection} lost {@code amount} health to a hit.
     */
    default void damageTaken(int connection, double amount) {
    }

    /**
     * The player of {@code connection} gave back {@code amount} health, to itself or to an ally.
     */
    default void healed(int connection, double amount) {
    }

    /**
     * The hero of {@code connection} spent {@code amount} mana, on an attack or an ability.
     */
    default void manaSpent(int connection, double amount) {
    }
}
