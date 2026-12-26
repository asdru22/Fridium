package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Keeps its holder at 1 health through a killing hit, behind a shield that takes {@code shield} damage for
 * {@link #SECONDS}, then not again for {@code cooldown} seconds. The cooldown is the hero's, in its
 * {@link CooldownsComponent}: taking the item off, leaving the level or loading the game does not make it ready.
 * Cooldown reduction, meant for what a player uses, does not shorten it. A holder without cooldowns is never saved.
 */
public record LastStand(float cooldown, double shield) implements Perk {
    /**
     * Its id among the hero's {@link io.github.asdru22.fridium.combat.Cooldowns}, one for every level and item.
     */
    static final String ID = "perk.last_stand";
    private static final float SECONDS = 4;

    @Override
    public boolean survives(Entity self, Entity attacker, Hit fatal) {
        var cooldowns = self.getComponent(CooldownsComponent.class).map(c -> c.cooldowns).filter(c -> c.ready(ID));
        if (cooldowns.isEmpty()) return false;
        cooldowns.get().start(ID, cooldown);
        // Whatever shield there was is used up, or the hit would not kill.
        self.addComponent(AbsorbComponent.class, new AbsorbComponent(shield, SECONDS));
        return true;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("shield", shield, "seconds", (double) SECONDS, "cooldown", (double) cooldown);
    }
}
