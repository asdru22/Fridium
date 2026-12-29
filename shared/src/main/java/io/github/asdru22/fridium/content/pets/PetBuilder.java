package io.github.asdru22.fridium.content.pets;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Builds a {@link PetDef}, started by {@link PetDef#builder}. Every part must be set but the stats; stats it names none
 * of start at 0.
 */
final class PetBuilder {
    private final String id;
    private SpriteRef look;
    private ActorSounds sounds;
    private final Map<Stat, Double> stats = new EnumMap<>(Stat.class);
    private float speed;
    private Strike strike;
    private float aggroRange;
    private float leash;

    PetBuilder(String id) {
        this.id = id;
    }

    PetBuilder look(SpriteRef look) {
        this.look = look;
        return this;
    }

    PetBuilder sounds(ActorSounds sounds) {
        this.sounds = sounds;
        return this;
    }

    /**
     * Sets the base value of {@code stat}.
     */
    PetBuilder stat(Stat stat, double value) {
        stats.put(stat, value);
        return this;
    }

    /**
     * Tiles per second it walks.
     */
    PetBuilder speed(float speed) {
        this.speed = speed;
        return this;
    }

    PetBuilder strike(Strike strike) {
        this.strike = strike;
        return this;
    }

    /**
     * Tiles within which it goes after a foe.
     */
    PetBuilder aggroRange(float aggroRange) {
        this.aggroRange = aggroRange;
        return this;
    }

    /**
     * Tiles from its owner past which it is brought back.
     */
    PetBuilder leash(float leash) {
        this.leash = leash;
        return this;
    }

    /**
     * The pet, registered in {@link Pets}: only call it for a constant there.
     *
     * @throws NullPointerException if the look, the sounds or the strike are missing
     */
    PetDef register() {
        Objects.requireNonNull(look, id + ": no look");
        Objects.requireNonNull(sounds, id + ": no sounds");
        Objects.requireNonNull(strike, id + ": no strike");
        return Pets.REGISTRY.register(new PetDef(id, look, sounds, new BaseStats(stats), speed, strike, aggroRange, leash));
    }
}
