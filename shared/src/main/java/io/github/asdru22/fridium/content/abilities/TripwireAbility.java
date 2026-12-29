package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Tripwire: the caster's next {@link #SHOTS} shots, if made within {@link #WAIT} seconds ({@link Effects#TRIPWIRE}), get
 * an electric wire between where they stop, at most {@link #LENGTH} tiles long and cut short by a wall. It stays for
 * {@link #SECONDS} seconds and hurts each foe that touches it for {@link #DAMAGE}, grown as any ability's, every
 * {@link #EVERY} seconds. A hero has one at a time: a new one takes the place of the last.
 */
public final class TripwireAbility implements Ability {
    public static final int SHOTS = 2;
    /**
     * Seconds the caster has for its shots.
     */
    public static final float WAIT = 6;
    /**
     * Longest wire, in tiles.
     */
    public static final float LENGTH = 6;
    /**
     * Seconds the wire stays.
     */
    public static final float SECONDS = 6;
    /**
     * Seconds between two times it hurts the same foe.
     */
    public static final float EVERY = 0.5f;
    /**
     * Flat damage each time, before {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 6;
    private static final double COST = 25;
    private static final float COOLDOWN = 8;

    @Override
    public String id() {
        return "tripwire";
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
        return Map.of("shots", (double) SHOTS,
            "wait", (double) WAIT,
            "range", (double) LENGTH,
            "seconds", (double) SECONDS,
            "damage", stats.abilityDamage(DAMAGE),
            "every", (double) EVERY);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(StatsComponent.class).ifPresent(stats ->
            caster.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, Effects.TRIPWIRE, WAIT)));
    }
}
