package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Raising Guard taunts the foes within {@code reach} onto the hero for {@code seconds}, and each hit it blocks
 * makes it last {@code longer} seconds more, up to {@code most} seconds in all.
 */
public record Challenge(ReachShape reach, float seconds, float longer, float most) implements BraceUpgrade {
    @Override
    public void cast(World world, Entity self) {
        self.getComponent(TransformComponent.class).ifPresent(t -> {
            var targets = new Targeting();
            targets.refresh(world);
            Taunting.taunt(targets, self, HitboxComponent.middle(self, t.pos), reach, seconds);
            AreaFlash.spawn(world, t.pos, reach.width(), AreaLook.DANGER, Taunting.FLASH_SECONDS);
        });
    }

    @Override
    public void blocked(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        self.getComponent(EffectsComponent.class).ifPresent(fx -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.extend(Effects.GUARDING, longer, Abilities.GUARD.seconds(stats) + most)));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("radius", (double) reach.width(), "seconds", (double) seconds, "longer", (double) longer,
            "most", (double) most);
    }
}
