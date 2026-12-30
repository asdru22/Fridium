package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Messages as a client sends them that heard all the server said: they name the hero's body and the item as they are now.
 */
final class Asks {
    private Asks() {
    }

    /**
     * Sends {@code input} to the hero {@code connection} has in {@code match} now.
     */
    static void input(Match match, int connection, Protocol.Input input) {
        name(match, connection, input);
        match.handle(connection, input);
    }

    /**
     * {@link #input(Match, int, Protocol.Input)} for the match the party is in.
     */
    static void input(Matches matches, int connection, Protocol.Input input) {
        name(matches.match(), connection, input);
        matches.handle(connection, input);
    }

    private static void name(Match match, int connection, Protocol.Input input) {
        match.world().each(PlayerInputComponent.class, ClientConnectionComponent.class, (in, client) -> {
            if (client.connectionId() == connection) input.body = in.body;
        });
    }

    static Protocol.SellItem sell(Player player, int cell) {
        var sell = new Protocol.SellItem();
        sell.cell = cell;
        sell.seen = stamp(player, cell);
        return sell;
    }

    static Protocol.DropItem drop(Player player, int cell) {
        var drop = new Protocol.DropItem();
        drop.cell = cell;
        drop.seen = stamp(player, cell);
        return drop;
    }

    private static int stamp(Player player, int cell) {
        return player.sheet.inventory().get(cell).map(ItemInstance::stamp).orElse(0);
    }
}
