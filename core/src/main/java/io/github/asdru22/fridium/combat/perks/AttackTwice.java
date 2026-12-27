package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.AttackCountComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Every {@code every}th attack of its holder's weapon is made again at once ({@link AttackBoost#repeats}): a swing strikes
 * whom it hit with all its strikes again, a bow or staff shoots another shot. Attacks count whether they hit or not, the
 * ones made again do not. Taking this off, or a new body, starts the count over.
 */
public record AttackTwice(int every) implements Perk {
    @Override
    public AttackBoost attacking(Entity self, AttackBoost boost) {
        var count = self.getOrAdd(AttackCountComponent.class, AttackCountComponent::new);
        if (++count.attacks < every) return boost;
        count.attacks = 0;
        return boost.again();
    }

    @Override
    public void takenOff(Entity self) {
        self.removeComponent(AttackCountComponent.class);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("every", (double) every);
    }
}
