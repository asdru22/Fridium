package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.RiposteComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each hit taken or blocked while braced adds {@code damage}, grown by the level of the hero's weapon, to every hit of the
 * next dash, counting {@code most} hits at most. Added after the hero's stats, which change nothing about it. Kept until that dash, even once Brace is over;
 * leaving the level forgets it.
 */
public record Riposte(double damage, int most) implements BraceUpgrade, DashUpgrade {
    @Override
    public void hurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        count(self);
    }

    @Override
    public void blocked(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        count(self);
    }

    private void count(Entity self) {
        var riposte = self.getOrAdd(RiposteComponent.class, RiposteComponent::new);
        riposte.hits = Math.min(most, riposte.hits + 1);
    }

    @Override
    public Hit charged(Entity self, Hit hit) {
        int hits = self.getComponent(RiposteComponent.class).map(riposte -> riposte.hits).orElse(0);
        self.removeComponent(RiposteComponent.class);
        return hit.withAmount(hit.amount() + damage * Combat.strength(self).damage() * hits);
    }

    @Override
    public void forgotten(Entity self) {
        self.removeComponent(RiposteComponent.class);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", damage * stats.strength().damage(), "most", (double) most);
    }
}
