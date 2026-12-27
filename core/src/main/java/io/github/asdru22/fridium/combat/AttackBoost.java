package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * What the {@link Perk}s of an attacker make of one attack of its weapon as a whole, settled as it starts
 * ({@link Perk#attacking}) and kept to its end: every strike of a combo, every foe an arrow passes through.
 *
 * @param power   what the damage of each of its hits is multiplied by
 * @param repeats times it is made again right after, at no further cost and without counting as another attack
 */
public record AttackBoost(double power, int repeats) {
    /**
     * An attack as the weapon makes it.
     */
    public static final AttackBoost NONE = new AttackBoost(1, 0);

    /**
     * That of the attack {@code attacker} starts now. Ask once per attack started: a perk may count it, or use up what
     * it had saved for it.
     */
    public static AttackBoost of(Entity attacker) {
        var boost = NONE;
        var perks = attacker.getComponent(PerksComponent.class);
        if (perks.isPresent()) for (var perk : perks.get().all()) boost = perk.attacking(attacker, boost);
        return boost;
    }

    /**
     * This with every hit {@code factor} times as strong.
     */
    public AttackBoost times(double factor) {
        return new AttackBoost(power * factor, repeats);
    }

    /**
     * This made once more.
     */
    public AttackBoost again() {
        return new AttackBoost(power, repeats + 1);
    }
}
