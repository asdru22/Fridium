package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;

/**
 * What its planter makes of a {@link TotemDef}, fixed when the totem is planted. Only an ability's totems get their
 * owner's; an artefact plants with {@link #NONE}.
 *
 * @param seconds  seconds added to the def's lifetime
 * @param health   factor on its health
 * @param power    how strong what it does is: 1 as defined, 1.2 for 20% more
 * @param standing totems from one source its owner may have standing at once
 */
public record TotemBoost(float seconds, double health, float power, int standing) {
    /**
     * The totem as defined, one at a time.
     */
    public static final TotemBoost NONE = new TotemBoost(0, 1, 1, 1);

    public TotemBoost {
        if (seconds < 0 || health <= 0 || power <= 0 || standing < 1)
            throw new IllegalArgumentException("A totem needs positive health and power, and room for one");
    }

    /**
     * What a planter with {@code stats} makes of its totems.
     */
    public static TotemBoost of(StatsComponent stats) {
        return new TotemBoost((float) stats.value(Stat.TOTEM_SECONDS), stats.power(Stat.TOTEM_HEALTH),
            (float) stats.power(Stat.TOTEM_POWER), 1 + (int) Math.round(stats.value(Stat.TOTEM_COUNT)));
    }

    /**
     * Seconds a totem of {@code def} stands if nothing hits it.
     */
    public float lifetime(TotemDef def) {
        return def.lifetime() + seconds;
    }
}
