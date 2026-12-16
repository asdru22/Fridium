package io.github.asdru22.fridium.combat.totems;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.Map;

/**
 * Hurts every foe within the totem's radius for {@code damage}, scaled by its owner's
 * {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}, and pushes them {@code knockback} tiles away from it.
 */
public record PulseDamage(double damage, float knockback) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        var at = pulse.at();
        var hit = Combat.abilityHit(pulse.owner(), damage);
        var struck = new ArrayList<Struck>();
        Hits.eachTarget(pulse.world(), pulse.hits(), pulse.totem(), (target, t) -> {
            var away = new Vector2(t.pos.x - at.x, t.pos.y - at.y);
            if (away.len() <= pulse.radius()) struck.add(new Struck(target, away.isZero() ? away.set(1, 0) : away.nor()));
        });
        // Landed after the search: a hit makes its target invulnerable, which would change what the search finds.
        for (var s : struck) pulse.hits().land(pulse.totem(), s.target, hit, s.away, knockback);
    }

    private record Struck(Entity target, Vector2 away) {
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(damage));
    }
}
