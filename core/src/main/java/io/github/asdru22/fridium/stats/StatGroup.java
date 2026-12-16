package io.github.asdru22.fridium.stats;

/**
 * The columns of the stat sheet, from left to right. Each {@link Stat} says which it falls in.
 */
public enum StatGroup {
    /**
     * What every hero fights with: health, damage, defense, mana and so on.
     */
    BASIC,
    /**
     * What only changes abilities and artefacts.
     */
    SKILL,
    /**
     * What has nothing to do with fighting.
     */
    OTHER
}
