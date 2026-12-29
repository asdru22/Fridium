package io.github.asdru22.fridium.content.pets;

import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * A kind of pet: a creature a hero summons that fights for the hero's team, goes after foes that come near and follows
 * its owner otherwise. It has health, so foes go after it too. Data only, built into an entity by
 * {@link io.github.asdru22.fridium.combat.spawn.PetSpawner}.
 *
 * @param id         unique among pets; its name is the bundle's {@code pet.<id>.name}
 * @param look       the strip of {@code characters/} clients draw it with
 * @param sounds     what it sounds like in a fight; the same for all that share a look
 * @param stats      stats it spawns with
 * @param speed      tiles per second it walks; above a hero's, so it keeps up
 * @param strike     how it attacks
 * @param aggroRange tiles within which it goes after a foe
 * @param leash      tiles from its owner past which it is brought back to the owner's side
 */
public record PetDef(String id, SpriteRef look, ActorSounds sounds, BaseStats stats, float speed, Strike strike,
                     float aggroRange, float leash) {
    public PetDef {
        if (leash <= aggroRange) throw new IllegalArgumentException("Pet " + id + " needs a leash longer than its aggro range");
    }

    /**
     * Starts a pet with {@code id}; it registers itself in {@link Pets} when its builder's {@link PetBuilder#register}
     * is called.
     */
    static PetBuilder builder(String id) {
        return new PetBuilder(id);
    }
}
