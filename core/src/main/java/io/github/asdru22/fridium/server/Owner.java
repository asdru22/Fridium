package io.github.asdru22.fridium.server;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;

/**
 * Whose something in a game is: the player with id {@code uid}, which the game gave it and its computer keeps for this
 * game only. The name is only what the player is called, and may change. {@code uid} is null for a hero from a save
 * made before saves kept ids: it belongs to the first player who joins under its name, and to that player's id from
 * then on.
 */
record Owner(String uid, String name) {
    /**
     * The one of {@code things} that is the player's with id {@code uid}, called {@code name}: by id if there is one,
     * otherwise one no id has yet, by name (case ignored).
     */
    static <T> Optional<T> find(Collection<T> things, Function<T, Owner> owner, String uid, String name) {
        return things.stream().filter(t -> uid != null && uid.equals(owner.apply(t).uid)).findFirst()
            .or(() -> things.stream().filter(t -> owner.apply(t).uid == null
                && owner.apply(t).name.equalsIgnoreCase(name)).findFirst());
    }
}
