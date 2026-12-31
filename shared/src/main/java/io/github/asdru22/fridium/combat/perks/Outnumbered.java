package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.FoesComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Its holder's hits, whether of its weapon, an ability or an artefact, deal {@code percent} percent more damage for each
 * living foe it can see within {@code reach} of it as the hit lands, up to {@code most} percent. Not those of its
 * pets and totems. Needs a {@link FoesComponent}.
 */
public record Outnumbered(double percent, ReachShape reach, double most) implements Perk {
    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return hit.scaled(1 + Math.min(most, percent * foesNear(self)) / 100);
    }

    private int foesNear(Entity self) {
        var foes = self.getComponent(FoesComponent.class).orElse(null);
        var at = self.getComponent(TransformComponent.class).orElse(null);
        if (foes == null || at == null) return 0;
        var near = new int[1];
        // Some may have died since they were collected.
        foes.targets().eachHostile(self, HitboxComponent.middle(self, at.pos), reach, foe -> {
            if (Combat.alive(foe)) near[0]++;
        });
        return near[0];
    }

    /**
     * {@code per_foe}, {@code near} (tiles) and {@code most}: names that its artefact's action does not use.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("per_foe", percent, "near", (double) reach.width(), "most", most);
    }
}
