package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.systems.npc.VisitSystem;

/**
 * What a client has its player's hero do in the world: walk, fight, and use the things in reach. Handed to the systems
 * that do it, which check whether it can. Does nothing while the hero is not in the world. Tick thread only.
 */
final class HeroRequests {
    private final Roster roster;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    private final VisitSystem visits;

    HeroRequests(Roster roster, PickupSystem pickups, ChestSystem chests, VisitSystem visits) {
        this.roster = roster;
        this.pickups = pickups;
        this.chests = chests;
        this.visits = visits;
    }

    /**
     * Adds what each of these messages does, by connection id.
     */
    void listen(MessageHandlers<Integer> handlers) {
        handlers
            .on(Protocol.Input.class, this::input)
            .on(Protocol.Interact.class, (id, m) -> interact(id, m.id))
            .on(Protocol.LeaveNpc.class, (id, m) -> leaveNpc(id));
    }

    private void input(int connection, Protocol.Input input) {
        roster.withBody(connection).flatMap(player -> player.hero.getComponent(PlayerInputComponent.class))
            .ifPresent(in -> in.add(input));
    }

    /**
     * Queues the player's click on a thing in the world for {@link PickupSystem}, {@link ChestSystem} and
     * {@link VisitSystem}: each acts only on its own kind of thing, and checks reach. Doors and graves work by holding
     * instead ({@link Protocol.Input#held}).
     */
    private void interact(int connection, int id) {
        roster.withBody(connection).ifPresent(player -> {
            pickups.request(player.hero, id);
            chests.request(player.hero, id);
            visits.request(player.hero, id);
        });
    }

    /**
     * The player of {@code connection} closed the window of the NPC it dealt with.
     */
    private void leaveNpc(int connection) {
        roster.withBody(connection).ifPresent(player -> visits.leave(player.hero));
    }
}
