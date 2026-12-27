package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each attack of its holder takes {@code cost} of its own health, whether it hits or not, and each kill gives {@code heal}
 * back. The price is no hit: nothing shields from it, answers it or counts it as damage taken. It never brings its holder
 * below 1 health: with too little for the whole price the attack takes nothing, but deals only {@code unpaid} percent of
 * its damage, so running dry is no way to swing for free. Nothing is taken while time stands still ({@link TimeStop}),
 * where nothing would give it back.
 */
public record BloodPrice(double cost, double heal, double unpaid) implements Perk {
    /**
     * Health the price always leaves.
     */
    private static final double SPARED = 1;

    @Override
    public double onAttack(HitResolver hits, Entity self, double mana) {
        if (TimeStop.stopped(self)) return 1;
        var health = self.getComponent(HealthComponent.class);
        if (health.isEmpty() || health.get().current() - cost < SPARED) return unpaid / 100;
        health.get().set(health.get().current() - cost);
        return 1;
    }

    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        hits.healing().heal(self, self, heal);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("cost", cost, "heal", heal, "unpaid", unpaid);
    }
}
