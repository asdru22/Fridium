package io.github.asdru22.fridium.content.pets;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * A kind of pet: a creature a hero summons that fights for the hero's team, goes after foes that come near and follows
 * its owner otherwise. It has health, so foes go after it too. Data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.PetSpawner}.
 *
 * @param id         unique among pets
 * @param name       what players call it
 * @param look       the strip of {@code characters/} clients draw it with
 * @param stats      stats it spawns with
 * @param speed      tiles per second it walks; above a hero's, so it keeps up
 * @param strike     how it attacks
 * @param aggroRange tiles within which it goes after a foe
 * @param leash      tiles from its owner past which it is brought back to the owner's side
 */
public record PetDef(String id, String name, SpriteRef look, Map<Stat, Double> stats, float speed, Strike strike,
                     float aggroRange, float leash) {
    public PetDef {
        if (leash <= aggroRange) throw new IllegalArgumentException("Pet " + id + " needs a leash longer than its aggro range");
    }

    /**
     * A pet that registers itself in {@link Pets}, so only call it for a constant there.
     */
    static PetDef of(String id, String name, SpriteRef look, Map<Stat, Double> stats, float speed, Strike strike,
                     float aggroRange, float leash) {
        return Pets.REGISTRY.register(new PetDef(id, name, look, stats, speed, strike, aggroRange, leash));
    }

    /**
     * A fresh {@link StatsComponent} with {@link #stats}: stats belong to one pet, so each spawn gets its own.
     */
    public StatsComponent newStats() {
        var result = new StatsComponent();
        stats.forEach(result::with);
        return result;
    }
}
