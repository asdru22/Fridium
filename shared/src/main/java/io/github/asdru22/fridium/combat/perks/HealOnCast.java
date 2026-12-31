package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Casting an ability heals its holder and every ally within {@code reach} by {@code amount} health. Only a cast that
 * cost mana does: free leaps would heal without end.
 */
public record HealOnCast(double amount, ReachShape reach) implements Perk {
    @Override
    public void onCast(HitResolver hits, World world, Entity self, double paid) {
        if (paid <= 0) return;
        self.getComponent(TransformComponent.class).ifPresent(t -> {
            var targets = new Targeting();
            targets.refresh(world);
            targets.eachAlly(self, HitboxComponent.middle(self, t.pos), reach, ally -> hits.healing().heal(self, ally, amount));
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("heal", amount, "radius", (double) reach.width());
    }
}
