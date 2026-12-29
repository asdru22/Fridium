package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Server side: {@link NpcWindow#RAISE}, the blacksmiths of one {@link Match}. A blacksmith keeps nothing: it raises any
 * item of a hero, worn or in the bag, that is below the depth being played to exactly that depth. The one way an item's
 * level changes during play.
 */
final class SmithService implements NpcService {
    private final Outbox outbox;
    private final LevelRecorder recorder;
    private final Customers customers;
    private final int depth;

    /**
     * Blacksmiths at {@code depth} ({@link Place#depth}); where that is 0 they raise nothing.
     */
    SmithService(Outbox outbox, LevelRecorder recorder, Customers customers, int depth) {
        this.outbox = outbox;
        this.recorder = recorder;
        this.customers = customers;
        this.depth = depth;
    }

    @Override
    public void listen(MessageHandlers<Integer> handlers) {
        handlers.on(Protocol.RaiseItem.class, this::raise);
    }

    @Override
    public void opened(int connection, Entity npc) {
        var state = new Protocol.SmithState();
        state.depth = depth;
        outbox.toOne(connection, state);
    }

    /**
     * Raises the item {@code asked} names for the player of {@code connection}, whose living hero must have that
     * blacksmith's window open and still be near it. A late or double click, or one on an item since moved, does nothing.
     */
    private void raise(int connection, Protocol.RaiseItem asked) {
        // A click from a window of another depth offered another level for another price.
        if (asked.to != depth) return;
        customers.living(connection).filter(player -> Npc.visited(player.hero, NpcWindow.RAISE, asked.npc).isPresent())
            .ifPresent(player -> {
                switch (player.sheet.raiseItem(asked.cell, asked.item, depth)) {
                    case BOUGHT -> {
                        recorder.itemRaised();
                        Log.info("Server", player.name + " raised cell " + asked.cell + " from level " + asked.item.level
                            + " to " + depth);
                        customers.changed(connection, player, HeroSheet.BOUGHT_PARTS);
                    }
                    case TOO_POOR -> {
                        var denied = new Protocol.Denied();
                        denied.reason = Txt.TRADE_TOO_POOR;
                        outbox.toOne(connection, denied);
                    }
                    case GONE -> {
                    }
                }
            });
    }
}
