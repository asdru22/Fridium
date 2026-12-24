package io.github.asdru22.fridium.combat;

/**
 * One hit, and what became of it: one on its way counts as {@link Result#LANDED} until the target avoids it.
 */
public record Hit(double amount, boolean crit, Kind hitKind, Result result) {
    public enum Kind {
        MELEE, RANGED, MAGIC
    }

    /**
     * How a hit ended. One that did not land dealt nothing; clients show a word instead of a number.
     */
    public enum Result {
        LANDED, DODGED, BLOCKED
    }

    /**
     * A hit that can still be dodged or blocked.
     */
    public Hit(double amount, boolean crit, Kind hitKind) {
        this(amount, crit, hitKind, Result.LANDED);
    }

    /**
     * This hit dealing {@code share} of its damage (1 = all of it), as a strike of a {@link Combo} does.
     */
    public Hit scaled(double share) {
        return withAmount(amount * share);
    }

    /**
     * This hit dealing {@code amount} damage instead.
     */
    public Hit withAmount(double amount) {
        return new Hit(amount, crit, hitKind, result);
    }

    /**
     * This hit as the target dodged it: no damage.
     */
    public Hit dodge() {
        return new Hit(0, false, hitKind, Result.DODGED);
    }

    /**
     * This hit as the target blocked it: no damage.
     */
    public Hit block() {
        return new Hit(0, false, hitKind, Result.BLOCKED);
    }
}
