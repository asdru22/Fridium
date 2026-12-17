package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.entities.AreaFlash;

import java.util.Map;

/**
 * Taunts every living foe within {@code radius} tiles of its wearer that can get angry ({@link AggroComponent}): for
 * {@code seconds} it chases the wearer alone, at any range, and hits from anyone else do not turn it. A later taunt,
 * by another wearer too, takes it over. Each taunted foe shows {@link Effects#TAUNTED} while it lasts, and the area
 * reached flashes on the floor for {@link #FLASH_SECONDS}.
 */
public record Taunt(float radius, float seconds) implements ArtefactAction {
    /**
     * Seconds the circle of the area reached shows on the floor.
     */
    public static final float FLASH_SECONDS = 0.6f;

    public Taunt {
        if (radius <= 0 || seconds <= 0) throw new IllegalArgumentException("radius and seconds must be positive");
    }

    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t -> {
            use.targets().eachHostile(use.user(), t.pos, radius, foe ->
                foe.getComponent(AggroComponent.class).ifPresent(aggro -> {
                    aggro.taunt(use.user(), seconds);
                    foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
                        .ifPresent(stats -> fx.apply(stats, Effects.TAUNTED, seconds)));
                }));
            AreaFlash.spawn(use.world(), t.pos.x, t.pos.y, radius, AreaLook.DANGER, FLASH_SECONDS);
        });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("radius", (double) radius, "seconds", (double) seconds);
    }
}
