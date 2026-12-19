package io.github.asdru22.fridium.combat;

/**
 * One hit. {@code dodged}: the target avoided it, so it dealt nothing; clients show "DODGE!" instead of a number.
 */
public record Hit(double amount, boolean crit, Kind hitKind, boolean dodged) {
    public enum Kind {
        MELEE, RANGED, MAGIC
    }

    /**
     * A hit that can still be dodged.
     */
    public Hit(double amount, boolean crit, Kind hitKind) {
        this(amount, crit, hitKind, false);
    }

    /**
     * This hit dealing {@code share} of its damage (1 = all of it), as a strike of a {@link Combo} does.
     */
    public Hit scaled(double share) {
        return new Hit(amount * share, crit, hitKind, dodged);
    }

    /**
     * This hit as the target dodged it: no damage.
     */
    public Hit dodge() {
        return new Hit(0, false, hitKind, true);
    }
}
