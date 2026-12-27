package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * An attack of a weapon as it was when it started: what its hits deal and which of the weapon's perks they meet. An arrow
 * in flight and the later strikes of a {@link Combo} keep it, so a weapon taken in hand before they land changes nothing
 * about them, for better or worse. Each target still rolls its own crit.
 *
 * @param plain      damage of a hit that does not crit
 * @param critical   damage of one that does
 * @param critChance chance to crit, from 0 to 1
 * @param perks      the attacker's perks for hits of its weapon ({@link Perk#ofWeapon}) at the start
 */
public record WeaponAttack(double plain, double critical, double critChance, Hit.Kind kind, List<Perk> perks) {
    /**
     * What {@code e} attacks with now; empty if it cannot attack.
     */
    public static Optional<WeaponAttack> of(Entity e) {
        return e.with(StatsComponent.class, AttackerComponent.class, (s, a) -> s.damage(false).flatMap(plain ->
            s.damage(true).map(critical -> new WeaponAttack(plain, critical, s.value(Stat.CRIT_CHANCE), a.kind(),
                HitResolver.perks(e).stream().filter(Perk::ofWeapon).toList()))));
    }

    /**
     * This attack dealing {@code share} of its damage (1 = all of it).
     */
    public WeaponAttack scaled(double share) {
        return new WeaponAttack(plain * share, critical * share, critChance, kind, perks);
    }

    /**
     * Its hit on one target, with a crit roll; it always crits if {@code crits}.
     */
    public Hit roll(RandomGenerator rng, boolean crits) {
        boolean crit = rng.nextDouble() < critChance || crits;
        return new Hit(crit ? critical : plain, crit, kind).byWeapon(perks);
    }
}
