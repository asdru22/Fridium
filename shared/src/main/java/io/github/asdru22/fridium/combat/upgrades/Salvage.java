package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Each foe a keg's blast kills takes {@code seconds} off the running cooldown of the ability that placed it, up to
 * {@code most} for all the kegs of one cast.
 */
public record Salvage(float seconds, float most) implements KegUpgrade {
    @Override
    public void killed(KegBlast blast, Entity foe) {
        var cast = blast.keg().cast;
        blast.keg().owner.getComponent(CooldownsComponent.class).map(c -> c.cooldowns)
            .filter(cooldowns -> !cooldowns.ready(cast.ability)).ifPresent(cooldowns -> {
                float cut = Math.min(seconds, most - cast.saved);
                cooldowns.shorten(cast.ability, cut);
                cast.saved += cut;
            });
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("cut", (double) seconds, "most", (double) most);
    }
}
