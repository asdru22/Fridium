package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.Chestplates;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What an enchanter offers, over every item of the game, so a new item or enchantment is held to it too.
 */
class OfferRollTest {
    private static final int SEEDS = 200;

    private static ItemInstance holding(ItemDef def, Enchant... enchants) {
        return new ItemInstance(def, List.of(enchants), null);
    }

    private static Enchant best(EnchantmentDef def) {
        return new Enchant(def, def.maxLevel());
    }

    /**
     * Whether every offer of {@code item} is another enchantment, may go on it and makes it better.
     */
    private static void assertFair(ItemInstance item) {
        var found = new HashSet<EnchantmentDef>();
        for (var offer : item.offers().list()) {
            var what = item + " offers " + offer;
            assertTrue(found.add(offer.def()), what);
            assertTrue(offer.def().fits(item.def().type()), what);
            assertTrue(item.canEnchant(offer.def()), what);
            assertNull(item.conflict(offer.def()), what);
            assertTrue(offer.level() > item.level(offer.def()), what);
            assertTrue(offer.level() <= offer.def().maxLevel(), what);
        }
    }

    /**
     * Every item an enchanter can do something for: all but artefacts.
     */
    private static List<ItemDef> enchantable() {
        return Items.all().stream().filter(def -> def.type() != ItemType.ARTEFACT).toList();
    }

    @Test
    void everyItemButArtefactsHasThreeToOfferWhileItHoldsNone() {
        for (var def : enchantable())
            for (int seed = 0; seed < SEEDS; seed++) {
                var item = ItemInstance.plain(def).seen(seed);
                assertEquals(OfferRoll.SHOWN, item.offers().list().size(), def.id());
                assertFair(item);
            }
    }

    /**
     * Three on offer that shut each other out would leave the item's last places empty for good.
     */
    @Test
    void everyItemCanFillItsThreePlaces() {
        for (var def : enchantable()) {
            var fitting = Enchantments.all().stream().filter(e -> e.fits(def.type())).toList();
            boolean filled = false;
            for (var a : fitting)
                for (var b : fitting)
                    for (var c : fitting)
                        filled |= a != b && b != c && a != c && Enchantments.compatible(a, b)
                            && Enchantments.compatible(b, c) && Enchantments.compatible(a, c);
            assertTrue(filled, def.id());
        }
    }

    /**
     * Buys random offers until none is left: every step is fair, and the end is an item with all it can ever hold.
     */
    @Test
    void buyingToTheEndOnlyEverImprovesAnItem() {
        var rng = new SplittableRandom(3);
        for (var def : enchantable())
            for (int run = 0; run < 20; run++) {
                var item = ItemInstance.plain(def).seen(rng.nextLong());
                int bought = 0;
                while (!item.offers().list().isEmpty()) {
                    var offer = item.offers().list().get(rng.nextInt(item.offers().list().size()));
                    item = item.withEnchant(offer);
                    assertEquals(offer.level(), item.level(offer.def()));
                    assertFair(item);
                    assertTrue(++bought <= ItemInstance.MAX_ENCHANTS * EnchantmentDef.LEVELS, def.id());
                }
                assertEquals(ItemInstance.MAX_ENCHANTS, item.enchants().size(), def.id());
                for (var e : item.enchants()) assertEquals(e.def().maxLevel(), e.level(), def.id());
            }
    }

    @Test
    void aFullItemIsOfferedOnlyHigherLevelsOfWhatItHas() {
        var full = holding(Chestplates.IRON_CHESTPLATE, best(Enchantments.THORNS),
            new Enchant(Enchantments.GROWTH, 3), new Enchant(Enchantments.LAST_STAND, 1));
        for (int seed = 0; seed < SEEDS; seed++) {
            var offers = full.seen(seed).offers().list();
            assertEquals(2, offers.size(), "thorns cannot get better");
            for (var offer : offers) assertTrue(full.level(offer.def()) > 0);
            assertTrue(offers.contains(new Enchant(Enchantments.GROWTH, 4)));
        }
    }

    @Test
    void anItemWithNothingLeftHasNoOffersYetWasSeen() {
        var done = holding(Helmets.IRON_HELMET, best(Enchantments.SIPHON), best(Enchantments.CLARITY),
            best(Enchantments.FOCUS)).seen(1);
        assertNotNull(done.offers());
        assertTrue(done.offers().list().isEmpty());
        assertSame(done, done.seen(2));
    }

    @Test
    void artefactsAreSeenButNeverOfferedAnything() {
        var seen = ItemInstance.plain(Artefacts.AMULET).seen(1);
        assertTrue(seen.offers().list().isEmpty());
        for (var def : Enchantments.all()) assertFalse(seen.canEnchant(def), def.id());
    }

    @Test
    void whatConflictsIsNeverOffered() {
        var item = holding(Chestplates.IRON_CHESTPLATE, new Enchant(Enchantments.PROTECTION, 1));
        for (int seed = 0; seed < SEEDS; seed++)
            for (var offer : item.seen(seed).offers().list()) assertNotSame(Enchantments.THORNS, offer.def());
    }

    @Test
    void highLevelsAreRarer() {
        var counts = new int[EnchantmentDef.LEVELS + 1];
        for (int seed = 0; seed < 5000; seed++)
            for (var offer : ItemInstance.plain(Chestplates.IRON_CHESTPLATE).seen(seed).offers().list())
                if (offer.def().maxLevel() == EnchantmentDef.LEVELS) counts[offer.level()]++;
        for (int level = 2; level <= EnchantmentDef.LEVELS; level++)
            assertTrue(counts[level] > 0 && counts[level] < counts[level - 1], "level " + level);
    }
}
