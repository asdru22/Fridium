package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.text.Txt;

/**
 * Server side: {@link NpcWindow#ENCHANT}, the enchanters of one {@link Match}. An enchanter keeps nothing itself: it
 * sees every item of a hero who opens its window, worn or in the bag, which then has offers of its own
 * ({@link io.github.asdru22.fridium.items.Offers}), and sells those. So any other enchanter shows the same, and two
 * players at one are never in each other's way. The one way enchanting happens during play.
 */
final class EnchantService implements NpcService {
    private final Outbox outbox;
    private final LevelRecorder recorder;
    private final Customers customers;

    /**
     * Enchanters whose first offers are rolled as {@code recorder} says.
     */
    EnchantService(Outbox outbox, LevelRecorder recorder, Customers customers) {
        this.outbox = outbox;
        this.recorder = recorder;
        this.customers = customers;
    }

    @Override
    public void listen(MessageHandlers<Integer> handlers) {
        handlers.on(Protocol.BuyOffer.class, (connection, m) -> buy(connection, m.npc, m.cell, m.offer, m.ticket));
    }

    @Override
    public void opened(int connection, Entity npc) {
        showOffers(connection);
    }

    @Override
    public void bagGrew(int connection) {
        showOffers(connection);
    }

    /**
     * Gives the items of the player of {@code connection} that no enchanter saw before their offers, and tells its
     * client. Never changes offers already made.
     */
    private void showOffers(int connection) {
        customers.living(connection).ifPresent(player -> {
            var changed = player.sheet.showOffers((item, twins) -> recorder.offerSeed(player.uid, item.id(), twins));
            if (changed.isEmpty()) return;
            recorder.offersRolled();
            customers.changed(connection, player, changed);
        });
    }

    /**
     * Buys offer number {@code offer} of the item in inventory cell {@code cell} for the player of {@code connection},
     * whose living hero must have the window of the enchanter with network id {@code id} open and still be near it.
     * {@code ticket} names the offers its client saw, so a late or double click, or one on an item since moved, does
     * nothing.
     */
    private void buy(int connection, int id, int cell, int offer, int ticket) {
        customers.living(connection).filter(player -> Npc.visited(player.hero, NpcWindow.ENCHANT, id).isPresent())
            .ifPresent(player -> {
                switch (player.sheet.buyOffer(cell, offer, ticket)) {
                    case BOUGHT -> {
                        recorder.offerBought();
                        Log.info("Server", player.name + " enchanted cell " + cell + ": "
                            + player.sheet.inventory().get(cell).orElseThrow().enchants());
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
