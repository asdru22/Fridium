package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TradeGoodsTest {
    private static final int MERCHANT = 7;
    private final List<Protocol.BuyItem> sent = new ArrayList<>();
    private final TradeGoods goods = new TradeGoods(sent::add);

    private void stock(int npc, boolean... sold) {
        var state = new Protocol.StockState();
        state.npc = npc;
        state.items = new Protocol.ItemData[sold.length];
        state.prices = new int[sold.length];
        for (int i = 0; i < sold.length; i++) {
            state.items[i] = sold[i] ? null : ItemInstance.plain(PaladinWeapons.DULL_SWORD, 4).toData();
            state.prices[i] = 10 * i;
        }
        goods.sync(state);
    }

    @BeforeEach
    void open() {
        stock(MERCHANT, false, false, true);
    }

    @Test
    void theChosenEntryIsAskedForByItsIndex() {
        assertFalse(goods.canAsk());
        goods.buy();
        assertTrue(sent.isEmpty());
        goods.choose(1);
        goods.buy();
        assertEquals(MERCHANT, sent.getFirst().npc);
        assertEquals(1, sent.getFirst().entry);
        assertEquals(10, goods.entries().get(1).price());
    }

    @Test
    void aDoubleClickAsksOnceUntilTheServerAnswers() {
        goods.choose(1);
        goods.buy();
        goods.buy();
        assertEquals(1, sent.size());
        // Someone else bought another entry meanwhile: no answer yet.
        stock(MERCHANT, true, false, true);
        assertFalse(goods.canAsk());
        goods.refused();
        goods.buy();
        assertEquals(2, sent.size());
        stock(MERCHANT, true, true, true);
        assertEquals(TradeGoods.NONE, goods.chosen());
        assertFalse(goods.canAsk());
    }

    @Test
    void soldEntriesCannotBeChosenAndAChosenOneIsForgottenOnceSold() {
        goods.choose(2);
        goods.choose(-5);
        goods.choose(9);
        assertEquals(TradeGoods.NONE, goods.chosen());
        goods.choose(0);
        stock(MERCHANT, true, false, true);
        assertEquals(TradeGoods.NONE, goods.chosen());
        goods.buy();
        assertTrue(sent.isEmpty(), "never its neighbour");
    }

    @Test
    void anotherMerchantStartsAfresh() {
        goods.choose(1);
        goods.buy();
        stock(MERCHANT + 1, false, false, false, false, false);
        assertEquals(TradeGoods.NONE, goods.chosen());
        goods.choose(4);
        assertTrue(goods.canAsk());
    }
}
