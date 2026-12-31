package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.TripwireBonusComponent;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Tripwire and Electric Field, which differ in how many shots they take: the caster's next {@link #shots} shots, if made
 * within {@link #WAIT} seconds, get an electric wire between where they stop, each piece at most {@link #length} tiles
 * long. Two make a wire, cut short by a wall; three close a triangle, which also hurts everyone inside. It stays for
 * {@link #seconds} seconds and hurts each foe it reaches for {@link #DAMAGE}, grown as any ability's and by its
 * {@link TripwireBonusComponent#power}, every {@link #EVERY} seconds. A hero has one at a time: a new one takes the place of the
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
     * Longest wire, in tiles, before {@link TripwireBonusComponent#length}.
     */
    public static final float LENGTH = 6;
    /**
     * Seconds the wire stays, before {@link TripwireBonusComponent#seconds}.
     */
    public static final float SECONDS = 6;
    /**
     * Seconds between two times it hurts the same foe.
     */
    public static final float EVERY = 0.5f;
    /**
     * Flat damage each time, before {@link TripwireBonusComponent#power} and what grows any ability's.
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
     * Longest wire of {@code hero}, in tiles.
     */
    public static float length(Entity hero) {
        return LENGTH + TripwireBonusComponent.of(hero).length();
    }

    /**
     * Seconds a wire of {@code hero} stays.
     */
    public static float seconds(Entity hero) {
        return SECONDS + TripwireBonusComponent.of(hero).seconds();
    }

    /**
     * What a wire of a hero with {@code stats} and no {@link TripwireBonusComponent} deals of {@code base} flat damage.
     */
    public static double damage(StatsComponent stats, double base) {
        return stats.abilityDamage(base);
    }

    /**
     * What a wire of {@code caster} deals of {@code base} flat damage, as a hit.
     */
    public static Hit hit(Entity caster, double base) {
        return Combat.abilityHit(caster, base * TripwireBonusComponent.of(caster).power());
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
            "range", (double) LENGTH,
            "seconds", (double) SECONDS,
            "damage", damage(stats, DAMAGE),
            "every", (double) EVERY);
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        caster.getComponent(StatsComponent.class).ifPresent(stats ->
            caster.getComponent(EffectsComponent.class).ifPresent(fx -> fx.apply(stats, effect, WAIT)));
    }

    @Override
    public void forgotten(Entity self) {
        EffectsComponent.end(self, effect);
        // Also one whose shots were all made and still fly, which the end of the effect leaves waiting.
        self.removeComponent(TripwireComponent.class);
    }
}
