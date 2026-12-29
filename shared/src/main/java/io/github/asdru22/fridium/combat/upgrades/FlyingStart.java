package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * A hero whose hook pulled it has {@link Effects#FLYING_START} for {@code seconds} from where it lands.
 */
public record FlyingStart(float seconds) implements HookUpgrade {
    @Override
    public void landed(World world, Entity self, Vector3 at) {
        self.getComponent(EffectsComponent.class).ifPresent(fx -> self.getComponent(StatsComponent.class)
            .ifPresent(stats -> fx.apply(stats, Effects.FLYING_START, seconds)));
    }

    /**
     * How much {@code faster} it attacks, in percent, and for how many {@code seconds}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("faster", DescriptionArgs.of(Effects.FLYING_START.stats()).args(stats).get("attack_speed"),
            "seconds", (double) seconds);
    }
}
