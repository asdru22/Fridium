package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.content.abilities.LightBeamAbility;

import java.util.Locale;
import java.util.Optional;

import static io.github.asdru22.fridium.stats.StatGroup.*;

public enum Stat {
    MAX_HEALTH(BASIC, 1),
    DAMAGE(BASIC, 0),
    CRIT_CHANCE(BASIC, true),
    CRIT_MULTIPLIER(BASIC, 0),
    DEFENSE(BASIC, 0),
    DODGE_CHANCE(BASIC, true),
    /**
     * Percent added to the damage of each hit it takes, before {@link #DEFENSE}: 20 makes hits hurt 20% more, -20 a
     * fifth less. At least -80, so nothing becomes immune.
     */
    DAMAGE_TAKEN(BASIC, -80),
    /**
     * Reach of the weapon's {@link io.github.asdru22.fridium.combat.AttackShape}, in tiles.
     */
    RANGE(BASIC, 0),
    /**
     * Distance a hit pushes its target, in tiles.
     */
    KNOCKBACK(BASIC, 0),
    /**
     * How fast the weapon's projectiles fly ({@link io.github.asdru22.fridium.content.items.ItemDef#projectile}), in
     * tiles per second.
     */
    PROJECTILE_SPEED(OTHER, 0),
    /**
     * Attacks per second. The wait after each attack is its inverse; at 0 the entity cannot attack.
     */
    ATTACK_SPEED(BASIC, 0),
    /**
     * Most mana the entity can hold; like {@link #MAX_HEALTH}, read once when its {@link io.github.asdru22.fridium.components.ability.ManaComponent} is made.
     */
    MAX_MANA(BASIC, 0),
    /**
     * Mana regained per second.
     */
    MANA_REGEN(BASIC, 0),
    /**
     * Mana each basic attack takes, as a staff's do. With less mana than this left, the entity cannot attack; 0, what
     * most weapons give, attacks for free.
     */
    ATTACK_MANA_COST(BASIC, 0),
    /**
     * Scales the flat damage of abilities. Flat modifiers and a base value add to the ability's own damage, then
     * percent and multiplier modifiers scale it. Ability hits never crit.
     */
    ABILITY_DAMAGE(BASIC, 0),
    /**
     * Walking speed, in tiles per second.
     */
    MOVE_SPEED(BASIC, 0),
    /**
     * Arrows added to each Arrow Rain, on top of {@link io.github.asdru22.fridium.content.abilities.ArrowRainAbility#ARROWS};
     * Rain Shots drops a share of them all.
     */
    ARROW_RAIN_ARROWS(SKILL, 0),
    /**
     * Percent added to the damage of Arrow Rain, whatever version of it, before {@link #ABILITY_DAMAGE}.
     */
    ARROW_RAIN_POWER(SKILL, 0),
    /**
     * Tiles added to the reach of each Light Beam, on top of {@link LightBeamAbility#RANGE}.
     */
    LIGHT_BEAM_RANGE(SKILL, 0),
    /**
     * Percent added to the damage of Light Beam, whatever version of it, before {@link #ABILITY_DAMAGE}.
     */
    LIGHT_BEAM_POWER(SKILL, 0),
    /**
     * Times each Light Beam bounces off walls. With any, it flies level, its whole range again after each bounce.
     */
    LIGHT_BEAM_BOUNCES(SKILL, 0),
    /**
     * Mana taken off the cost of each Dash, which never goes below 0.
     */
    DASH_MANA_CUT(SKILL, 0),
    /**
     * Percent added to the damage of each Dash, before {@link #ABILITY_DAMAGE}.
     */
    DASH_POWER(SKILL, 0),
    /**
     * Mana taken off the cost of every ability that plants a totem, which never goes below 0.
     */
    TOTEM_MANA_CUT(SKILL, 0),
    /**
     * Seconds added to the time each totem planted by an ability stands if nothing hits it: its health wears down
     * slower. This and the totem stats below leave artefacts' totems alone.
     */
    TOTEM_SECONDS(SKILL, 0),
    /**
     * Percent added to a totem's health: it survives more hits, but stands no longer untouched.
     */
    TOTEM_HEALTH(SKILL, 0),
    /**
     * Percent added to how strong a totem is ({@link io.github.asdru22.fridium.combat.TotemAction.Pulse#power}): what
     * that means is up to what it does.
     */
    TOTEM_POWER(SKILL, 0),
    /**
     * Totems from each ability that can stand at once, on top of the first.
     */
    TOTEM_COUNT(SKILL, 0),
    /**
     * Pets of each kind that can be alive at once, on top of the first, whether an ability or an artefact calls them.
     */
    PET_COUNT(SKILL, 0),
    /**
     * Seconds added to Brace.
     */
    BRACE_SECONDS(SKILL, 0),
    /**
     * Percent added to how strong Brace is.
     */
    BRACE_POWER(SKILL, 0),
    /**
     * Tiles added to how far the blast of each keg reaches, of Powder Keg and Minefield alike.
     */
    KEG_REACH(SKILL, 0),
    /**
     * Tiles added to how far away kegs can be placed.
     */
    KEG_RANGE(SKILL, 0),
    /**
     * Percent added to the damage of each keg, whatever version of Powder Keg placed it, before {@link #ABILITY_DAMAGE}.
     */
    KEG_POWER(SKILL, 0),
    /**
     * Percent taken off the cooldown of abilities and active artefacts: 10 makes them ready again 10% sooner. At most
     * 80, so nothing becomes free to spam.
     */
    COOLDOWN_REDUCTION(SKILL, 0, 80),
    /**
     * Tiles on the floor within which a hero takes a pile of coins.
     */
    COIN_PICKUP_RANGE(OTHER, 0),
    /**
     * Upward speed a jump starts with, in tiles per second: how high a hero jumps, under
     * {@link io.github.asdru22.fridium.components.physics.GravityComponent#ACTOR}.
     */
    JUMP_STRENGTH(OTHER, 0),
    /**
     * Jumps a hero may make in the air before it lands again.
     */
    AIR_JUMPS(OTHER, 0),
    /**
     * Moves loot toward the better: each point adds an entry's quality to its weight in a
     * {@link io.github.asdru22.fridium.content.loot.LootTable}. 0, what nothing grants, changes no drop; below 0 makes
     * good loot rarer, so it has no minimum.
     */
    LUCK(OTHER, Double.NEGATIVE_INFINITY);

    private final StatGroup group;
    private final boolean chance;
    final double min, max;

    /**
     * A stat of at least {@code min}, with no maximum.
     */
    Stat(StatGroup group, double min) {
        this(group, min, Double.POSITIVE_INFINITY);
    }

    Stat(StatGroup group, double min, double max) {
        this(group, min, max, false);
    }

    /**
     * A {@link #chance}, if {@code chance}, of at least 0.
     */
    Stat(StatGroup group, boolean chance) {
        this(group, 0, Double.POSITIVE_INFINITY, chance);
    }

    Stat(StatGroup group, double min, double max, boolean chance) {
        this.group = group;
        this.chance = chance;
        this.min = min;
        this.max = max;
    }

    /**
     * What commands and saves call it: its name in lower case.
     */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * The stat with this {@link #id}, if there is one.
     */
    public static Optional<Stat> byId(String id) {
        for (var stat : values()) if (stat.id().equals(id)) return Optional.of(stat);
        return Optional.empty();
    }

    /**
     * The column of the stat sheet that lists this stat.
     */
    public StatGroup group() {
        return group;
    }

    /**
     * Whether it is how often something happens, where 1 is always: descriptions say it in percent.
     */
    public boolean chance() {
        return chance;
    }

    /**
     * {@code v} kept between this stat's minimum and maximum.
     */
    public double clamp(double v) {
        return Math.clamp(v, min, max);
    }
}
