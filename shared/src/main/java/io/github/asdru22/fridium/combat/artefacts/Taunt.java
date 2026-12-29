package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Taunts the foes within {@code radius} tiles of its wearer onto them for {@code seconds}: see {@link Taunting}.
 */
public record Taunt(float radius, float seconds) implements ArtefactAction {
    public Taunt {
        if (radius <= 0 || seconds <= 0) throw new IllegalArgumentException("radius and seconds must be positive");
    }

    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t -> {
            Taunting.taunt(use.targets(), use.user(), t.pos, radius, seconds);
            AreaFlash.spawn(use.world(), t.pos.x, t.pos.y, radius, AreaLook.DANGER, Taunting.FLASH_SECONDS);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of("radius", (double) radius, "seconds", (double) seconds);
    }
}
