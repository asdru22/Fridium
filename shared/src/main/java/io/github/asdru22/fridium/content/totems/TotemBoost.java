package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;

import java.util.List;

/**
 * What its planter makes of a {@link TotemDef}, fixed when the totem is planted. Only an ability's totems get their
 * owner's; an artefact plants {@link #plain} ones.
 *
 * @param seconds  seconds added to the def's lifetime
 * @param health   factor on its health
 * @param power    how strong what it does is: 1 as defined, 1.2 for 20% more
 * @param standing totems from one source its owner may have standing at once
 * @param strength what the levels of its owner's items make of its damage and heals: a totem keeps that of the moment it
 *                 was planted, whatever its owner puts on later
 * @param upgrades what its owner's skills add to it beyond numbers
 */
public record TotemBoost(float seconds, double health, float power, int standing, Strength strength,
                         List<TotemUpgrade> upgrades) {
    /**
     * The totem as defined, one at a time.
     */
    public static final TotemBoost NONE = plain(Strength.NONE);

    public TotemBoost {
        if (seconds < 0 || health <= 0 || power <= 0 || standing < 1)
            throw new IllegalArgumentException("A totem needs positive health and power, and room for one");
        upgrades = List.copyOf(upgrades);
    }

    /**
     * A boost of numbers alone.
     */
    public TotemBoost(float seconds, double health, float power, int standing, Strength strength) {
        this(seconds, health, power, standing, strength, List.of());
    }

    /**
     * The totem as defined but for its {@code strength}, one at a time.
     */
    public static TotemBoost plain(Strength strength) {
        return new TotemBoost(0, 1, 1, 1, strength);
    }

    /**
     * What {@code planter} makes of the totems its abilities plant: its stats and its {@link TotemUpgrade}s.
     */
    public static TotemBoost of(Entity planter) {
        var numbers = planter.getComponent(StatsComponent.class).map(TotemBoost::of).orElse(NONE);
        var upgrades = planter.getComponent(AbilitiesComponent.class).map(a -> a.upgrades(TotemUpgrade.class))
            .orElse(List.of());
        return new TotemBoost(numbers.seconds, numbers.health, numbers.power, numbers.standing, numbers.strength,
            upgrades);
    }

    /**
     * What a planter with {@code stats} makes of the totems its abilities plant, by numbers alone.
     */
    public static TotemBoost of(StatsComponent stats) {
        return new TotemBoost((float) stats.value(Stat.TOTEM_SECONDS), stats.power(Stat.TOTEM_HEALTH),
            (float) stats.power(Stat.TOTEM_POWER), 1 + (int) Math.round(stats.value(Stat.TOTEM_COUNT)), stats.strength());
    }

    /**
     * Seconds a totem of {@code def} stands if nothing hits it.
     */
    public float lifetime(TotemDef def) {
        return def.lifetime() + seconds;
    }

    /**
     * How far a totem of {@code def} reaches.
     */
    public ReachShape reach(TotemDef def) {
        return def.action().reach(def.reach(), power);
    }
}
