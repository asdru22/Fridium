package io.github.asdru22.fridium.net.rtc;

import com.esotericsoftware.kryo.KryoException;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.ArcherWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.FromClient;
import io.github.asdru22.fridium.net.Milestone;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageCodecTest {
    @Test
    void aMessageComesBackAsItWasFromBehindAStamp() {
        var snapshot = new Protocol.Snapshot();
        snapshot.tick = 42;
        var entity = new Protocol.EntityState();
        entity.id = 7;
        entity.kind = NetKind.COIN;
        entity.f = 1.5f;
        entity.effects = new String[]{"burn"};
        snapshot.entities = new Protocol.EntityState[]{entity};
        var codec = new MessageCodec(Object.class);

        var bytes = codec.encode(snapshot);
        var stamped = new byte[bytes.length + 8];
        System.arraycopy(bytes, 0, stamped, 8, bytes.length);
        var read = (Protocol.Snapshot) new MessageCodec(Object.class).decode(stamped, 8);

        assertEquals(42, read.tick);
        assertEquals(7, read.entities[0].id);
        assertEquals(NetKind.COIN, read.entities[0].kind);
        assertEquals(1.5f, read.entities[0].f);
        assertArrayEquals(entity.effects, read.entities[0].effects);
        assertNull(read.entities[0].look);
    }

    /**
     * Snapshots wait for it over the internet, so it must be a milestone on both ends.
     */
    @Test
    void aChangedTileComesBackAsAMilestoneAndTheHostTakesNone() {
        var changed = new TileChange(3, 4, List.of(Blocks.DIRT.state(), Blocks.GRASS_PATH.state("ne"))).toMessage(9);
        var bytes = new MessageCodec(Object.class).encode(changed);
        var read = new MessageCodec(Object.class).decode(bytes, 0);
        assertInstanceOf(Milestone.class, read);
        assertEquals(TileChange.of(changed), TileChange.of((Protocol.TileChanged) read));
        assertThrows(KryoException.class, () -> new MessageCodec(FromClient.class).decode(bytes, 0));
    }

    @Test
    void aPropComesBackAsItIsAndTheHostTakesNone() {
        var state = new Protocol.PropState();
        state.tick = 12;
        state.standing = true;
        state.id = 300;
        state.prop = "door";
        state.waiting = new String[]{"Bob", "Zo\u00eb"};
        state.shut = true;
        var bytes = new MessageCodec(Object.class).encode(state);
        var read = (Protocol.PropState) new MessageCodec(Object.class).decode(bytes, 0);
        assertEquals(12, read.tick);
        assertTrue(read.standing);
        assertEquals(300, read.id);
        assertEquals("door", read.prop);
        assertNull(read.names);
        assertArrayEquals(state.waiting, read.waiting);
        assertTrue(read.shut);
        assertThrows(KryoException.class, () -> new MessageCodec(FromClient.class).decode(bytes, 0));

        var gone = new Protocol.PropGone();
        gone.tick = 13;
        gone.id = 300;
        var readGone = (Protocol.PropGone) new MessageCodec(Object.class)
            .decode(new MessageCodec(Object.class).encode(gone), 0);
        assertEquals(13, readGone.tick);
        assertEquals(300, readGone.id);
    }

    @Test
    void aStockKeepsTheGapsOfWhatWasSold() {
        var stock = new Protocol.StockState();
        stock.npc = 300;
        stock.items = new Protocol.ItemData[]{ItemInstance.plain(PaladinWeapons.DULL_SWORD, 7).toData(), null,
            ItemInstance.plain(ArcherWeapons.BOW).toData()};
        stock.prices = new int[]{20, 40, 60};
        var codec = new MessageCodec(Object.class);
        var read = (Protocol.StockState) codec.decode(codec.encode(stock), 0);
        assertEquals(300, read.npc);
        assertEquals(ItemInstance.plain(PaladinWeapons.DULL_SWORD, 7), ItemInstance.of(read.items[0]));
        assertNull(read.items[1]);
        assertEquals(ItemInstance.plain(ArcherWeapons.BOW), ItemInstance.of(read.items[2]));
        assertArrayEquals(stock.prices, read.prices);
        var closed = new Protocol.NpcVisit();
        closed.npc = Protocol.NpcVisit.NONE;
        var back = (Protocol.NpcVisit) codec.decode(codec.encode(closed), 0);
        assertEquals(Protocol.NpcVisit.NONE, back.npc);
        assertNull(back.kind);
    }

    @Test
    void aClickOnAnOfferReachesTheHostWhole() {
        var buy = new Protocol.BuyOffer();
        buy.npc = 300;
        buy.cell = 45;
        buy.offer = 2;
        buy.ticket = Integer.MIN_VALUE + 1;
        var read = (Protocol.BuyOffer) new MessageCodec(FromClient.class)
            .decode(new MessageCodec(Object.class).encode(buy), 0);
        assertEquals(300, read.npc);
        assertEquals(45, read.cell);
        assertEquals(2, read.offer);
        assertEquals(buy.ticket, read.ticket);
    }

    @Test
    void anItemToRaiseReachesTheHostAsItsPlayerSawIt() {
        var raise = new Protocol.RaiseItem();
        raise.npc = 300;
        raise.cell = 45;
        raise.to = 9;
        raise.seen = ItemInstance.plain(PaladinWeapons.DULL_SWORD, 3).seen(5).stamp();
        var read = (Protocol.RaiseItem) new MessageCodec(FromClient.class)
            .decode(new MessageCodec(Object.class).encode(raise), 0);
        assertEquals(300, read.npc);
        assertEquals(45, read.cell);
        assertEquals(9, read.to);
        assertEquals(raise.seen, read.seen);
    }

    @Test
    void nonsenseIsRefused() {
        var bytes = new byte[40];
        Arrays.fill(bytes, (byte) 0x7F);
        assertThrows(RuntimeException.class, () -> new MessageCodec(Object.class).decode(bytes, 0));
    }

    @Test
    void theHostReadsOnlyWhatClientsSend() {
        var any = new MessageCodec(Object.class);
        var host = new MessageCodec(FromClient.class);
        var input = new Protocol.Input();
        input.combo = "RLR\u00e8";
        assertEquals(input.combo, ((Protocol.Input) host.decode(any.encode(input), 0)).combo);
        assertInstanceOf(Protocol.StartMatch.class, host.decode(any.encode(new Protocol.StartMatch()), 0));
        var snapshot = any.encode(new Protocol.Snapshot());
        assertThrows(KryoException.class, () -> host.decode(snapshot, 0));
    }

    /**
     * Kryo makes an array or a collection as long as the message says before it reads what is in it, however deep in the
     * message it is.
     */
    @Test
    void whatClientsSendHoldsNoArrays() {
        for (var type : Protocol.class.getDeclaredClasses())
            if (FromClient.class.isAssignableFrom(type)) assertHoldsNoArrays(type, type.getSimpleName());
    }

    private static void assertHoldsNoArrays(Class<?> type, String path) {
        for (var field : type.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            var held = field.getType();
            var at = path + "." + field.getName();
            if (held.isPrimitive() || held.isEnum() || held == String.class) continue;
            assertEquals(Protocol.class, held.getDeclaringClass(), at + " may be of any length");
            assertHoldsNoArrays(held, at);
        }
    }

    @Test
    void aTextLongerThanItsMessageIsRefused() {
        var command = new Protocol.Command();
        command.line = "\u00e8";
        var bytes = new MessageCodec(Object.class).encode(command);
        // The length of a text that is not plain ASCII comes before it: here two bytes from the end.
        var claimed = Arrays.copyOf(bytes, bytes.length + 2);
        claimed[bytes.length - 3] = (byte) 0xFF;
        for (int i = bytes.length - 2; i < claimed.length - 1; i++) claimed[i] = (byte) 0xFF;
        claimed[claimed.length - 1] = 0x07;
        var error = assertThrows(KryoException.class, () -> new MessageCodec(Object.class).decode(claimed, 0));
        assertTrue(error.getMessage().contains("characters"), error.getMessage());
    }
}
