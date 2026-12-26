package io.github.asdru22.fridium.systems.render.window;

import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Client side: what the merchant whose window is open sells, as the server last said ({@link Protocol.StockState}), and
 * which entry the player chose. Nothing changes hands here: {@link #buy} only asks. {@link TradeWindow} shows it.
 */
public final class TradeGoods {
    /**
     * What {@link #chosen} is while nothing is.
     */
    public static final int NONE = -1;

    /**
     * One thing on sale.
     *
     * @param item  null once it was sold
     * @param price in coins
     */
    public record Entry(ItemInstance item, int price) {
        public boolean sold() {
            return item == null;
        }
    }

    private final Consumer<Protocol.BuyItem> send;
    private int merchant = Protocol.NpcVisit.NONE;
    private List<Entry> entries = List.of();
    private int chosen = NONE;
    /**
     * The entry asked for and not answered yet, or {@link #NONE}: a double click must not ask twice, as the player
     * would then be told that someone else was faster.
     */
    private int asked = NONE;

    public TradeGoods(Consumer<Protocol.BuyItem> send) {
        this.send = send;
    }

    /**
     * The stock is now {@code state}. An entry sold meanwhile is no longer chosen.
     */
    public void sync(Protocol.StockState state) {
        if (state.npc != merchant) forget();
        merchant = state.npc;
        var now = new ArrayList<Entry>();
        for (int i = 0; i < state.items.length; i++)
            now.add(new Entry(state.items[i] == null ? null : ItemInstance.plain(Items.get(state.items[i])),
                state.prices[i]));
        entries = List.copyOf(now);
        if (gone(chosen)) chosen = NONE;
        if (gone(asked)) asked = NONE;
    }

    /**
     * A window opened or closed: nothing is chosen in it.
     */
    public void forget() {
        chosen = NONE;
        asked = NONE;
    }

    /**
     * The server refused the purchase.
     */
    public void refused() {
        asked = NONE;
    }

    public List<Entry> entries() {
        return entries;
    }

    public int chosen() {
        return chosen;
    }

    /**
     * Chooses entry {@code entry}; a sold one cannot be.
     */
    public void choose(int entry) {
        if (!gone(entry)) chosen = entry;
    }

    /**
     * Whether something is chosen that was not asked for yet.
     */
    public boolean canAsk() {
        return chosen != NONE && asked == NONE;
    }

    /**
     * Asks the server for the chosen entry; whether the player can pay for it and carry it is for the server to say.
     */
    public void buy() {
        if (!canAsk()) return;
        asked = chosen;
        var message = new Protocol.BuyItem();
        message.npc = merchant;
        message.entry = chosen;
        send.accept(message);
    }

    private boolean gone(int entry) {
        return entry < 0 || entry >= entries.size() || entries.get(entry).sold();
    }
}
