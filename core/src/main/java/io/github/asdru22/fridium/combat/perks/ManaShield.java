package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * {@code percent} percent of the damage that defense and shields let through to its holder comes off its mana instead of its
 * health, each point of mana taking {@code perMana} damage; what the mana left cannot take, health does. What mana takes is
 * no damage: not in the number shown, not in the statistics, and it cannot kill.
 *
 * @param perMana grows with the level of what gives this, since the damage of mobs does and mana does not
 */
public record ManaShield(double percent, double perMana) implements Perk {
    @Override
    public Hit soaking(Entity self, Entity attacker, Hit hit) {
        var mana = self.getComponent(ManaComponent.class);
        if (mana.isEmpty()) return hit;
        double taken = Math.min(hit.amount() * percent / 100, mana.get().current() * perMana);
        mana.get().set(mana.get().current() - taken / perMana);
        return hit.withAmount(hit.amount() - taken);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("share", percent, "per_mana", perMana);
    }
}
