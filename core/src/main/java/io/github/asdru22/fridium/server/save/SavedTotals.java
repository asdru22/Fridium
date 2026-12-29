package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;

/**
 * One player's statistics as a save keeps them. A class of its own, so a change of the message
 * {@link Protocol.PlayerSummary} does not change what saves hold. Plain fields for the JSON reader.
 */
public final class SavedTotals {
    public String name;
    public HeroClass hero;
    public int level;
    public float damageDealt, damageTaken, healed;
    public int kills, deaths, coins, xp, abilities;
    public float manaSpent;

    /**
     * Null for null, a player with no statistics.
     */
    public static SavedTotals of(Protocol.PlayerSummary summary) {
        if (summary == null) return null;
        var saved = new SavedTotals();
        saved.name = summary.name;
        saved.hero = summary.hero;
        saved.level = summary.level;
        saved.damageDealt = summary.damageDealt;
        saved.damageTaken = summary.damageTaken;
        saved.healed = summary.healed;
        saved.kills = summary.kills;
        saved.deaths = summary.deaths;
        saved.coins = summary.coins;
        saved.xp = summary.xp;
        saved.abilities = summary.abilities;
        saved.manaSpent = summary.manaSpent;
        return saved;
    }

    public Protocol.PlayerSummary toSummary() {
        var summary = new Protocol.PlayerSummary();
        summary.name = name;
        summary.hero = hero;
        summary.level = level;
        summary.damageDealt = damageDealt;
        summary.damageTaken = damageTaken;
        summary.healed = healed;
        summary.kills = kills;
        summary.deaths = deaths;
        summary.coins = coins;
        summary.xp = xp;
        summary.abilities = abilities;
        summary.manaSpent = manaSpent;
        return summary;
    }
}
