package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.aftermaths.Pull;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.AftermathComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Its holder's hits pull the foes within {@code reach} of whoever was hit {@link #DISTANCE} tiles toward it
 * ({@link Pull}), then not again for {@link #COOLDOWN} seconds, counted by the hero's {@link CooldownsComponent}: a
 * holder without one never pulls. Cooldown reduction, meant for what a player uses, does not shorten it.
 */
public record Gravity(ReachShape reach) implements Perk {
    /**
     * Its id among the hero's {@link io.github.asdru22.fridium.combat.Cooldowns}.
     */
    static final String ID = "perk.gravity";
    private static final float COOLDOWN = 1, DISTANCE = 0.5f;

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        var cooldowns = self.getComponent(CooldownsComponent.class).map(c -> c.cooldowns).filter(c -> c.ready(ID));
        if (cooldowns.isEmpty()) return;
        cooldowns.get().start(ID, COOLDOWN);
        target.getOrAdd(AftermathComponent.class, AftermathComponent::new).add(new Pull(self, HitArea.lying(reach), DISTANCE));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("radius", (double) reach.width());
    }
}
