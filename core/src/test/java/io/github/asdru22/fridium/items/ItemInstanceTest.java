package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class ItemInstanceTest {
    private static final EnchantmentDef FOURTH = new EnchantmentDef("test_fourth", 2,
        level -> List.of(), level -> List.of());

    private static ItemInstance threeEnchants() {
        return ItemInstance.plain(TestItems.CHESTPLATE)
            .withEnchant(new Enchant(Enchantments.PROTECTION, 1))
            .withEnchant(new Enchant(Enchantments.GROWTH, 1))
            .withEnchant(new Enchant(Enchantments.LEECH, 1));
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
        var enchanted = plain.withEnchant(new Enchant(Enchantments.PROTECTION, 2));
        assertTrue(plain.enchants().isEmpty());
        assertEquals(2, enchanted.level(Enchantments.PROTECTION));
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
            .withEnchant(new Enchant(Enchantments.PROTECTION, 2))
            .withEnchant(new Enchant(Enchantments.LEECH, 1));
        assertEquals(item, ItemInstance.of(item.toData()));
        var plain = ItemInstance.plain(TestItems.SPEAR);
        assertEquals(plain, ItemInstance.of(plain.toData()));
        assertNull(ItemInstance.of(null));
    }

    @Test
    void enchantmentsKeepTheOrderTheyWereApplied() {
        var item = threeEnchants();
        assertEquals(List.of(Enchantments.PROTECTION, Enchantments.GROWTH, Enchantments.LEECH),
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
}
