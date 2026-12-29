package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Tripwire and Electric Field, which differ in how many shots they take: the caster's next {@link #shots} shots, if made
 * within {@link #WAIT} seconds, get an electric wire between where they stop, each piece at most {@link #length} tiles
 * long. Two make a wire, cut short by a wall; three close a triangle, which also hurts everyone inside. It stays for
 * {@link #seconds} seconds and hurts each foe it reaches for {@link #DAMAGE}, grown as any ability's and by
 * {@link Stat#TRIPWIRE_POWER}, every {@link #EVERY} seconds. A hero has one at a time: a new one takes the place of the
 * last.
 */
public final class TripwireAbility implements Ability {
    /**
     * Shots of a Tripwire, and of an Electric Field.
     */
    public static final int SHOTS = 2, FIELD_SHOTS = 3;
    /**
     * Seconds the caster has for its shots.
     */
    public static final float WAIT = 6;
    /**
     * Longest wire, in tiles, before {@link Stat#TRIPWIRE_LENGTH}.
     */
    public static final float LENGTH = 6;
    /**
     * Seconds the wire stays, before {@link Stat#TRIPWIRE_SECONDS}.
     */
    public static final float SECONDS = 6;
    /**
     * Seconds between two times it hurts the same foe.
     */
    public static final float EVERY = 0.5f;
    /**
     * Flat damage each time, before {@link Stat#TRIPWIRE_POWER} and {@link Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 6;
    private static final double COST = 25;
    private static final float COOLDOWN = 8;

    private final String id;
    private final EffectDef effect;
    private final int shots;

    /**
     * @param effect what the caster has while its shots are awaited, whose
     *               {@link io.github.asdru22.fridium.combat.effects.TieShots} rule ties {@code shots} of them
     */
    TripwireAbility(String id, EffectDef effect, int shots) {
        this.id = id;
        this.effect = effect;
        this.shots = shots;
    }

    /**
     * Longest wire of a hero with {@code stats}, in tiles.
     */
    public static float length(StatsComponent stats) {
        return LENGTH + (float) stats.value(Stat.TRIPWIRE_LENGTH);
    }

    /**
     * Seconds a wire of a hero with {@code stats} stays.
     */
    public static float seconds(StatsComponent stats) {
        return SECONDS + (float) stats.value(Stat.TRIPWIRE_SECONDS);
    }

    /**
     * What a wire of a hero with {@code stats} deals of {@code base} flat damage.
     */
    public static double damage(StatsComponent stats, double base) {
        return stats.abilityDamage(base * stats.power(Stat.TRIPWIRE_POWER));
    }

    /**
     * {@link #damage} as a hit of {@code caster}.
     */
    public static Hit hit(Entity caster, double base) {
        return Combat.abilityHit(caster,
            caster.getComponent(StatsComponent.class).map(s -> base * s.power(Stat.TRIPWIRE_POWER)).orElse(base));
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return COST;
    }

    @Override
    public float cooldown() {
        return COOLDOWN;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("shots", (double) shots,
            "wait", (double) WAIT,
            "range", (double) length(stats),
            "seconds", (double) seconds(stats),
            "damage", damage(stats, DAMAGE),
            "every", (double) EVERY);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(StatsComponent.class).ifPresent(stats ->
            caster.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, effect, WAIT)));
    }
}
