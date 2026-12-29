package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.MessageHandlers;

import java.util.Collection;

/**
 * Server side: what happens in one {@link io.github.asdru22.fridium.content.npcs.NpcWindow}. {@link NpcServices} says
 * who has it open; what a player asks for in it reaches the service through the messages it {@link #listen listens} to,
 * and is only granted while the hero still {@link io.github.asdru22.fridium.entities.Npc#visited visits} the NPC.
 */
interface NpcService {
    /**
     * Adds what this window's own client messages do, by connection id.
     */
    void listen(MessageHandlers<Integer> handlers);

    /**
     * {@code party} plays in the room of {@code npc}: called once per NPC, as the match's
     * first tick starts, or as it comes if that is later.
     */
    default void met(Entity npc, Collection<Player> party) {
    }

    /**
     * The player of {@code connection} opens the window of {@code npc}: send its client what it shows. The message that
     * opens it follows.
     */
    void opened(int connection, Entity npc);

    /**
     * Items were added to the bag of the player of {@code connection}, which has the window open, other than by this
     * service.
     */
    default void bagGrew(int connection) {
    }
}
