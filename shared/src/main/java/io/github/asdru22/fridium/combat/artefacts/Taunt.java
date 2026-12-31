package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Taunts the foes within {@code reach} of its wearer onto them for {@code seconds}: see {@link Taunting}.
 */
public record Taunt(ReachShape reach, float seconds) implements ArtefactAction {
    public Taunt {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t -> {
            Taunting.taunt(use.targets(), use.user(), HitboxComponent.middle(use.user(), t.pos), reach, seconds);
            AreaFlash.spawn(use.world(), t.pos, reach.width(), AreaLook.DANGER, Taunting.FLASH_SECONDS);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of("radius", (double) reach.width(), "seconds", (double) seconds);
    }
}
