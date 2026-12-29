package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.ManaDrain;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.abilities.ChargedShotAbility;
import io.github.asdru22.fridium.content.abilities.LightBeamAbility;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * A full charge keeps growing, up to {@code damage} flat damage more after {@code seconds}, for {@code mana} each
 * second it grows. It stays as it is without that mana, or once it is as big as it gets. One that is already
 * {@link ChargeComponent#paid} grows for nothing.
 */
public record Overcharge(double damage, float seconds, double mana) implements BeamUpgrade {
    @Override
    public boolean pastFull(Entity self, ChargeComponent charge, float delta, CombatRecord record) {
        if (!ManaDrain.holds(self, charge.past)) return false;
        if (charge.over >= 1 || !charge.paid && !ManaDrain.take(self, mana * delta, record)) return true;
        charge.over = Math.min(1, charge.over + delta / seconds);
        charge.extra = damage * charge.over;
        return true;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", LightBeamAbility.damage(stats, ChargedShotAbility.FULL_DAMAGE + damage),
            "seconds", (double) seconds, "mana", mana);
    }
}
