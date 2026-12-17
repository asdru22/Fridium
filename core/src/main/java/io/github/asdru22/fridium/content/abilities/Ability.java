package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Something a character casts with a click combo, paying {@link #manaCost()} from its mana, then waiting out its
 * {@link #cooldown()}. As {@link DescriptionArgs}, it gives the numbers its skill's description names (none unless it
 * overrides {@link #args}); the skill adds mana cost and cooldown.
 */
public interface Ability extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * Unique; what the server sends, so the client names the ability itself.
     */
    String id();

    String name();

    double manaCost();

    /**
     * Seconds before it can be cast again, before {@link io.github.asdru22.fridium.stats.Stat#COOLDOWN_REDUCTION};
     * 0 for none. Counted under its {@link #id} in the caster's
     * {@link io.github.asdru22.fridium.combat.Cooldowns}.
     */
    default float cooldown() {
        return 0;
    }

    /**
     * Casts the ability. {@code target} is the floor point under the cursor, on the f and g axes. Called outside
     * {@link World} iteration, so it may spawn entities.
     */
    void cast(World world, Entity caster, Vector2 target);
}
