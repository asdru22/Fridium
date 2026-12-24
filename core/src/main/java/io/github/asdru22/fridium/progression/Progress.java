package io.github.asdru22.fridium.progression;

import io.github.asdru22.fridium.content.progression.LevelCurve;

/**
 * A player's level, XP towards the next level and coins for the current game session. It belongs to the player, not
 * to one hero, so it is kept on death and across levels; it is never saved.
 */
public final class Progress {
    private int level;
    /**
     * XP gained since the last level-up; always below {@link #xpToNext}, and 0 at {@link LevelCurve#MAX_LEVEL}.
     */
    private int xp;
    private int coins;

    /**
     * Starts at {@code level}, 0 to {@link LevelCurve#MAX_LEVEL}, with no XP or coins.
     */
    public Progress(int level) {
        this(level, 0, 0);
    }

    /**
     * Starts at {@code level} with {@code xp} towards the next one and {@code coins}.
     *
     * @throws IllegalArgumentException for a level out of range, XP that would already be another level, or negative
     *                                  values
     */
    public Progress(int level, int xp, int coins) {
        if (level < 0 || level > LevelCurve.MAX_LEVEL) throw new IllegalArgumentException("No level " + level);
        this.level = level;
        if (xp < 0 || xp > 0 && xp >= xpToNext()) throw new IllegalArgumentException("No XP " + xp + " at " + level);
        if (coins < 0) throw new IllegalArgumentException("Negative coins " + coins);
        this.xp = xp;
        this.coins = coins;
    }

    public Progress() {
        this(0);
    }

    public int level() {
        return level;
    }

    public int xp() {
        return xp;
    }

    /**
     * XP still to gain for the next level, counted from the last level-up; 0 at {@link LevelCurve#MAX_LEVEL}.
     */
    public int xpToNext() {
        return level >= LevelCurve.MAX_LEVEL ? 0 : LevelCurve.xpToNext(level);
    }

    public int coins() {
        return coins;
    }

    /**
     * Adds {@code amount} XP, levelling up as many times as it pays for; what is left over counts towards the next
     * level. XP is lost at {@link LevelCurve#MAX_LEVEL}. Returns the number of levels gained.
     *
     * @throws IllegalArgumentException for a negative amount
     */
    public int gainXp(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Negative XP " + amount);
        int before = level;
        if (level >= LevelCurve.MAX_LEVEL) return 0;
        xp = (int) Math.min(Integer.MAX_VALUE, (long) xp + amount);
        while (level < LevelCurve.MAX_LEVEL && xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
        }
        if (level >= LevelCurve.MAX_LEVEL) xp = 0;
        return level - before;
    }

    /**
     * @throws IllegalArgumentException for a negative amount
     */
    public void addCoins(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Negative coins " + amount);
        coins += amount;
    }

    /**
     * @throws IllegalArgumentException for a negative amount
     */
    public void setCoins(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Negative coins " + amount);
        coins = amount;
    }

    /**
     * All XP gained since level 0, what each level took included.
     */
    public int totalXp() {
        int total = xp;
        for (int l = 0; l < level; l++) total += LevelCurve.xpToNext(l);
        return total;
    }

    /**
     * Goes to the level and XP a hero who gained {@code total} XP since level 0 has. Returns the number of levels
     * gained, negative for levels lost.
     *
     * @throws IllegalArgumentException for a negative total
     */
    public int setTotalXp(int total) {
        if (total < 0) throw new IllegalArgumentException("Negative XP " + total);
        int before = level;
        level = 0;
        xp = 0;
        gainXp(total);
        return level - before;
    }

    /**
     * Takes {@code amount} coins if there are that many; false and no change otherwise.
     *
     * @throws IllegalArgumentException for a negative amount
     */
    public boolean spend(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Negative coins " + amount);
        if (amount > coins) return false;
        coins -= amount;
        return true;
    }
}
