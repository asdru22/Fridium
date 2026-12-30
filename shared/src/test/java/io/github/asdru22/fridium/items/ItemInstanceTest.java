package io.github.asdru22.fridium.items;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class ItemInstanceTest {
    private static final EnchantmentDef FOURTH = new EnchantmentDef("test_fourth", 2,
        Set.of(ItemType.CHESTPLATE), 30, (level, item) -> List.of(), (level, item) -> List.of());

    private static ItemInstance threeEnchants() {
        return ItemInstance.plain(TestItems.CHESTPLATE)
            .withEnchant(new Enchant(Enchantments.PROTECTION, 1))
            .withEnchant(new Enchant(Enchantments.GROWTH, 1))
            .withEnchant(new Enchant(Enchantments.LAST_STAND, 1));
    }

    @Test
    void plainItemHasNoEnchantments() {
        var sword = ItemInstance.plain(TestItems.SWORD);
        assertTrue(sword.enchants().isEmpty());
        assertEquals(sword, ItemInstance.plain(TestItems.SWORD));
    }

    @Test
    void withEnchantReturnsANewInstance() {
        var plain = ItemInstance.plain(TestItems.SWORD);
        var enchanted = plain.withEnchant(new Enchant(Enchantments.FINISHER, 2));
        assertTrue(plain.enchants().isEmpty());
        assertEquals(2, enchanted.level(Enchantments.FINISHER));
        assertNotEquals(plain, enchanted);
    }

    @Test
    void fourthDifferentEnchantmentIsRefused() {
        var item = threeEnchants();
        assertFalse(item.canEnchant(FOURTH));
        assertThrows(IllegalStateException.class, () -> item.withEnchant(new Enchant(FOURTH, 1)));
    }

    @Test
    void applyingAnEnchantmentItHasReplacesItsLevel() {
        var item = threeEnchants();
        assertTrue(item.canEnchant(Enchantments.GROWTH));
        var upgraded = item.withEnchant(new Enchant(Enchantments.GROWTH, 3));
        assertEquals(3, upgraded.enchants().size());
        assertEquals(3, upgraded.level(Enchantments.GROWTH));
        assertEquals(1, upgraded.withEnchant(new Enchant(Enchantments.GROWTH, 1)).level(Enchantments.GROWTH));
    }

    @Test
    void levelIsCappedAtTheEnchantmentsMax() {
        var item = ItemInstance.plain(TestItems.SWORD)
            .withEnchant(new Enchant(Enchantments.LEECH, Enchantments.LEECH.maxLevel() + 5));
        assertEquals(Enchantments.LEECH.maxLevel(), item.level(Enchantments.LEECH));
    }

    @Test
    void itemDataRoundTrips() {
        var item = ItemInstance.plain(TestItems.SWORD)
            .withEnchant(new Enchant(Enchantments.FINISHER, 2))
            .withEnchant(new Enchant(Enchantments.LEECH, 1));
        assertEquals(item, ItemInstance.of(item.toData()));
        var plain = ItemInstance.plain(TestItems.SPEAR);
        assertEquals(plain, ItemInstance.of(plain.toData()));
        assertNull(ItemInstance.of(null));
    }

    @Test
    void enchantmentsKeepTheOrderTheyWereApplied() {
        var item = threeEnchants();
        assertEquals(List.of(Enchantments.PROTECTION, Enchantments.GROWTH, Enchantments.LAST_STAND),
            item.enchants().stream().map(Enchant::def).toList());
    }

    @Test
    void incompatibleEnchantmentIsRefused() {
        var item = ItemInstance.plain(TestItems.CHESTPLATE).withEnchant(new Enchant(Enchantments.PROTECTION, 1));
        assertFalse(item.canEnchant(Enchantments.THORNS));
        assertSame(Enchantments.PROTECTION, item.conflict(Enchantments.THORNS));
        assertThrows(IllegalStateException.class, () -> item.withEnchant(new Enchant(Enchantments.THORNS, 1)));
        assertTrue(item.canEnchant(Enchantments.GROWTH));
        assertNull(item.conflict(Enchantments.GROWTH));
    }

    @Test
    void reapplyingAnEnchantmentIsNeverAConflict() {
        var item = ItemInstance.plain(TestItems.CHESTPLATE).withEnchant(new Enchant(Enchantments.THORNS, 1));
        assertTrue(item.canEnchant(Enchantments.THORNS));
        assertEquals(2, item.withEnchant(new Enchant(Enchantments.THORNS, 2)).level(Enchantments.THORNS));
    }

    @Test
    void anEnchantmentOfAnotherKindOfItemIsRefused() {
        var sword = ItemInstance.plain(TestItems.SWORD);
        assertFalse(sword.canEnchant(Enchantments.PROTECTION));
        assertThrows(IllegalStateException.class, () -> sword.withEnchant(new Enchant(Enchantments.PROTECTION, 1)));
    }

    @Test
    void offersTellTwoItemsApartButNotWhatTheyAre() {
        var plain = ItemInstance.plain(TestItems.SWORD);
        var seen = plain.seen(1);
        assertNull(plain.offers());
        assertNotEquals(plain, seen);
        assertEquals(seen, plain.seen(1));
        assertNotEquals(seen, plain.seen(2));
        assertSame(plain.def(), seen.def());
    }

    @Test
    void anItemIsSeenOnlyOnce() {
        var seen = ItemInstance.plain(TestItems.SWORD).seen(1);
        assertSame(seen, seen.seen(2));
    }

    @Test
    void enchantingRollsNewOffersOnlyForAnItemThatHadSome() {
        var plain = ItemInstance.plain(TestItems.SWORD);
        var enchant = new Enchant(Enchantments.LEECH, 1);
        assertNull(plain.withEnchant(enchant).offers());
        var seen = plain.seen(1);
        var bought = seen.withEnchant(enchant);
        assertNotEquals(seen.offers(), bought.offers());
        assertNotEquals(seen.offers().ticket(), bought.offers().ticket());
        assertEquals(bought, seen.withEnchant(enchant), "the next offers are decided with the first");
    }

    @Test
    void anOfferNeedsItsTicketAndAPlaceInTheList() {
        var item = ItemInstance.plain(TestItems.SWORD).seen(1);
        int ticket = item.offers().ticket();
        for (int i = 0; i < 3; i++) assertEquals(item.offers().list().get(i), item.offer(i, ticket).orElseThrow());
        assertTrue(item.offer(-1, ticket).isEmpty());
        assertTrue(item.offer(3, ticket).isEmpty());
        assertTrue(item.offer(0, ticket + 1).isEmpty());
        assertTrue(ItemInstance.plain(TestItems.SWORD).offer(0, 0).isEmpty(), "never seen");
    }

    @Test
    void aClientGetsTheOffersButNotWhatComesAfterThem() {
        var item = ItemInstance.plain(TestItems.SWORD).seen(1);
        var copy = ItemInstance.of(item.toData());
        assertEquals(item.offers().list(), copy.offers().list());
        assertEquals(item.offers().ticket(), copy.offers().ticket());
        assertEquals(0, copy.offers().next());
        assertNotEquals(0, item.offers().next());

        assertNull(ItemInstance.of(ItemInstance.plain(TestItems.SWORD).toData()).offers(), "never seen");
        var done = new ItemInstance(TestItems.SWORD, 1, List.of(), Offers.of(List.of(), 3));
        assertEquals(List.of(), ItemInstance.of(done.toData()).offers().list(), "nothing left");
    }

    /**
     * A client must tell an item no enchanter saw from one with nothing left, so null and empty stay apart on the wire.
     */
    @Test
    void offersSurviveTheWire() {
        var kryo = new Kryo();
        Network.register(kryo);
        var done = new ItemInstance(TestItems.SWORD, 1, List.of(), Offers.of(List.of(), 3));
        for (var item : List.of(ItemInstance.plain(TestItems.SWORD), ItemInstance.plain(TestItems.SWORD).seen(1), done)) {
            var out = new Output(256, -1);
            kryo.writeObject(out, item.toData());
            var back = kryo.readObject(new Input(out.toBytes()), Protocol.ItemData.class);
            assertEquals(ItemInstance.of(item.toData()), ItemInstance.of(back));
        }
    }

    @Test
    void theLevelIsPartOfTheItemAndFollowsEveryCopy() {
        var sixth = ItemInstance.plain(TestItems.SWORD, 6);
        assertNotEquals(ItemInstance.plain(TestItems.SWORD), sixth);
        assertEquals(1, ItemInstance.plain(TestItems.SWORD).level());
        var enchanted = sixth.seen(3).withEnchant(new Enchant(Enchantments.LEECH, 1));
        assertEquals(6, enchanted.level());
        assertEquals(6, enchanted.toData().level);
        assertEquals(sixth, ItemInstance.of(sixth.toData()));
        assertThrows(IllegalArgumentException.class, () -> ItemInstance.plain(TestItems.SWORD, 0));
        var data = sixth.toData();
        data.level = 0;
        assertThrows(IllegalArgumentException.class, () -> ItemInstance.of(data));
    }

    @Test
    void theStampTellsApartWhatAPlayerCanTellApart() {
        var plain = ItemInstance.plain(TestItems.SWORD);
        var seen = plain.seen(1);
        var enchant = new Enchant(Enchantments.LEECH, 1);
        var stamps = List.of(plain, ItemInstance.plain(TestItems.HELMET), ItemInstance.plain(TestItems.SWORD, 2), seen,
            plain.seen(2), plain.withEnchant(enchant), seen.withEnchant(enchant)).stream().map(ItemInstance::stamp).toList();
        assertEquals(stamps.size(), stamps.stream().distinct().count(), stamps.toString());
        assertEquals(plain.stamp(), ItemInstance.plain(TestItems.SWORD).stamp(), "a twin");
        assertEquals(seen.stamp(), ItemInstance.of(seen.toData()).stamp(), "the client's copy");
    }
}
