package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Server side: {@link NpcWindow#TRADE}, the merchants of one {@link Match}. Each sells one {@link Stock} to the whole
 * party, first come first served, rolled as the party first meets it and kept in the room's {@link LevelState}. Every
 * player with the window open is sent the stock again after each purchase.
 */
final class TradeService implements NpcService {
    private final World world;
    private final Outbox outbox;
    private final LevelRecorder recorder;
    private final LootPlace place;
    private final Customers customers;
    /**
     * What each merchant met so far sells.
     */
    private final Map<Entity, Stock> stocks = new HashMap<>();

    /**
     * Merchants of {@code world} selling what is found at {@code place}, their stocks kept by {@code recorder}.
     */
    TradeService(World world, Outbox outbox, LevelRecorder recorder, LootPlace place, Customers customers) {
        this.world = world;
        this.outbox = outbox;
        this.recorder = recorder;
        this.place = place;
        this.customers = customers;
    }

    @Override
    public void listen(MessageHandlers<Integer> handlers) {
        handlers.on(Protocol.BuyItem.class, (connection, m) -> buy(connection, m.npc, m.entry));
    }

    @Override
    public void met(Entity npc, Collection<Player> party) {
        var heroes = EnumSet.noneOf(HeroClass.class);
        for (var player : party) heroes.add(player.sheet.kind());
        stocks.put(npc, recorder.stock(npc, rng -> Stock.roll(Items.all(), place, heroes, party.size(), rng)));
    }

    @Override
    public void opened(int connection, Entity npc) {
        outbox.toOne(connection, message(npc));
    }

    /**
     * Sells entry {@code entry} of the merchant with network id {@code id} to the player of {@code connection}, whose
     * living hero must have its window open and still be near it. Refused with a reason it is told, unless the merchant
     * or the entry is none it can see: then nothing happens.
     */
    private void buy(int connection, int id, int entry) {
        customers.living(connection).ifPresent(player -> Npc.visited(player.hero, NpcWindow.TRADE, id).ifPresent(npc -> {
            var stock = stocks.get(npc);
            if (!stock.has(entry)) return;
            var answer = stock.buy(entry, player.sheet);
            if (answer.refusal != null) {
                var denied = new Protocol.Denied();
                denied.reason = answer.refusal;
                outbox.toOne(connection, denied);
                return;
            }
            recorder.stockSold();
            Log.info("Server", player.name + " bought " + stock.item(entry).def().id() + " for " + stock.price(entry));
            customers.changed(connection, player, HeroSheet.BOUGHT_PARTS);
            var message = message(npc);
            world.each(VisitComponent.class, ClientConnectionComponent.class, (visit, c) -> {
                if (visit.npc() == npc) outbox.toOne(c.connectionId(), message);
            });
        }));
    }

    private Protocol.StockState message(Entity npc) {
        var stock = stocks.get(npc);
        var message = new Protocol.StockState();
        message.npc = npc.getComponent(NetIdComponent.class).orElseThrow().id();
        message.items = new Protocol.ItemData[stock.size()];
        message.prices = new int[stock.size()];
        for (int i = 0; i < stock.size(); i++) {
            message.items[i] = stock.sold(i) ? null : stock.item(i).toData();
            message.prices[i] = stock.price(i);
        }
        return message;
    }
}
