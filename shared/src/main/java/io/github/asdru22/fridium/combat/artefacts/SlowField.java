package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Leaves a circle as wide as {@code reach} where its wearer stands for {@code seconds}, in which foes have {@code effect}
 * and their projectiles fly at {@code pace} times their speed: see {@link SlowFieldComponent}. It stays there: one that
 * followed would trail behind the wearer on its own screen, which is ahead of the server.
 */
public record SlowField(EffectDef effect, float pace, ReachShape reach, float seconds) implements ArtefactAction {
    public SlowField {
        if (!(pace > 0 && pace < 1)) throw new IllegalArgumentException("pace must be between 0 and 1");
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            AreaFlash.spawn(use.world(), t.pos, reach.width(), AreaLook.SLOW, seconds)
                .addComponent(SlowFieldComponent.class, new SlowFieldComponent(use.user(), reach, effect, pace)));
    }

    /**
     * {@code slow}: percent of their speed foes lose.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of("slow", 100 * (1 - (double) pace), "radius", (double) reach.width(), "seconds", (double) seconds);
    }
}
