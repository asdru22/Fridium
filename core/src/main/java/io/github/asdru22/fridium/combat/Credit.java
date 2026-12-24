package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.OptionalInt;

/**
 * Server side: which player a hit counts for. A hero's hits count for its player; a pet's or a totem's for the player of
 * its owner. Projectiles land with their shooter as attacker, so they need nothing here. Players are named by
 * connection id, not by hero entity, so damage dealt before a respawn still counts for the same player.
 */
public final class Credit {
    /**
     * Owners followed at most, so a loop of owners cannot hang the server.
     */
    private static final int MAX_DEPTH = 8;

    private Credit() {
    }

    /**
     * The connection id of the player {@code attacker}'s hits count for, or empty for a mob, an entity without an owner
     * or a null attacker.
     */
    public static OptionalInt ownerOf(Entity attacker) {
        var e = attacker;
        for (int depth = 0; e != null && depth < MAX_DEPTH; depth++) {
            var connection = e.getComponent(ClientConnectionComponent.class);
            if (connection.isPresent()) return OptionalInt.of(connection.get().connectionId());
            e = owner(e);
        }
        return OptionalInt.empty();
    }

    /**
     * The entity behind {@code attacker}'s hits: its owner's owner and so on, through pets and totems; the attacker
     * itself when it has no owner, and null for a null attacker. Mobs go after this one when hit.
     */
    public static Entity sourceOf(Entity attacker) {
        var e = attacker;
        for (int depth = 0; e != null && depth < MAX_DEPTH; depth++) {
            var owner = owner(e);
            if (owner == null) return e;
            e = owner;
        }
        return e;
    }

    /**
     * Whether both are the same hero: a player's hero that came back from death is a new entity, but what its earlier
     * body planted is still its own.
     */
    public static boolean sameHero(Entity a, Entity b) {
        if (a == b) return true;
        var player = ownerOf(a);
        return player.isPresent() && player.equals(ownerOf(b));
    }

    /**
     * Who summoned or planted {@code e}, or null.
     */
    static Entity owner(Entity e) {
        var pet = e.getComponent(FollowOwnerComponent.class);
        if (pet.isPresent()) return pet.get().owner();
        return e.getComponent(TotemComponent.class).map(t -> t.owner).orElse(null);
    }
}
