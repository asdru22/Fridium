package io.github.asdru22.fridium.server;

import java.util.Optional;
import java.util.Set;

/**
 * The players an {@link NpcService} deals with, as the {@link Match} knows them.
 */
interface Customers {
    /**
     * The player of {@code connection}, if its hero is in the world and not dying.
     */
    Optional<Player> living(int connection);

    /**
     * The service changed the {@code changed} parts of the player's sheet: its hero follows them and its client is told.
     */
    void changed(int connection, Player player, Set<HeroSheet.Part> changed);
}
