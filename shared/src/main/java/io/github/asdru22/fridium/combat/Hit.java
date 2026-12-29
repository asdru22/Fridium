package io.github.asdru22.fridium.combat;

import java.util.List;

/**
 * One hit, and what became of it: one on its way counts as {@link Result#LANDED} until the target avoids it.
 *
 * @param weapon whether it is an attack of the attacker's own weapon, as {@link Combat#attack} makes it, and not one of
 *               an ability, an artefact or an answer to another hit: only such hits meet the weapon's enchantments
 * @param with   for a weapon's hit, the perks of that weapon ({@link Perk#ofWeapon}) it meets, those the attacker had as
 *               the {@link WeaponAttack} started; null for those it has as the hit lands
 * @param ignored share of the target's defense that does not count against it, from 0 to 1
 */
public record Hit(double amount, boolean crit, Kind hitKind, Result result, boolean weapon, List<Perk> with,
                  double ignored) {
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
     * A hit that can still be dodged or blocked, not a weapon's.
     */
    public Hit(double amount, boolean crit, Kind hitKind) {
        this(amount, crit, hitKind, Result.LANDED);
    }

    /**
     * One that ended as {@code result}, such as a client hears of: it need not know whether a weapon dealt it.
     */
    public Hit(double amount, boolean crit, Kind hitKind, Result result) {
        this(amount, crit, hitKind, result, false, null, 0);
    }

    /**
     * This hit as an attack of the attacker's weapon.
     */
    public Hit byWeapon() {
        return byWeapon(null);
    }

    /**
     * This hit as an attack of a weapon with {@code perks}, whatever its attacker wears as it lands.
     */
    public Hit byWeapon(List<Perk> perks) {
        return new Hit(amount, crit, hitKind, result, true, perks, ignored);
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
        return new Hit(amount, crit, hitKind, result, weapon, with, ignored);
    }

    /**
     * This hit going past {@code share} of its target's defense, from 0 to 1.
     */
    public Hit ignoring(double share) {
        return new Hit(amount, crit, hitKind, result, weapon, with, share);
    }

    /**
     * This hit as the target dodged it: no damage.
     */
    public Hit dodge() {
        return new Hit(0, false, hitKind, Result.DODGED, weapon, with, ignored);
    }

    /**
     * This hit as the target blocked it: no damage.
     */
    public Hit block() {
        return new Hit(0, false, hitKind, Result.BLOCKED, weapon, with, ignored);
    }
}
