package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoadoutTest {
    private static double value(Loadout loadout, Stat stat) {
        return loadout.stats().evaluate(stat, 0);
    }

    @Test
    void nothingWornGivesNothing() {
        var loadout = Loadout.of(List.of());
        assertEquals(0, value(loadout, Stat.DEFENSE), 1e-9);
        assertTrue(loadout.perks().isEmpty());
    }

    @Test
    void plainItemsGiveTheirOwnStats() {
        var chest = ItemInstance.plain(TestItems.CHESTPLATE);
        var expected = TestItems.CHESTPLATE.stats().evaluate(Stat.MAX_HEALTH, 0);
        assertEquals(expected, value(Loadout.of(List.of(chest)), Stat.MAX_HEALTH), 1e-9);
    }

    @Test
    void enchantmentBonusesAddToTheItemsAndGrowWithLevel() {
        var chest = ItemInstance.plain(TestItems.CHESTPLATE);
        var plain = Loadout.of(List.of(chest));
        for (int level = 1; level <= Enchantments.PROTECTION.maxLevel(); level++) {
            var enchanted = Loadout.of(List.of(chest.withEnchant(new Enchant(Enchantments.PROTECTION, level))));
            assertEquals(value(plain, Stat.DEFENSE) + 5 * level, value(enchanted, Stat.DEFENSE), 1e-9);
        }
    }

    @Test
    void perksComeFromEnchantmentsInOrder() {
        var loadout = Loadout.of(List.of(
            ItemInstance.plain(TestItems.SWORD).withEnchant(new Enchant(Enchantments.LEECH, 2)),
            ItemInstance.plain(TestItems.CHESTPLATE).withEnchant(new Enchant(Enchantments.THORNS, 1))));
        assertEquals(List.of(new WeaponHits(new HealOnHit(2)), new Thorns(2)), loadout.perks());
    }

    @Test
    void eachCallBuildsFreshStats() {
        var worn = List.of(ItemInstance.plain(TestItems.CHESTPLATE));
        assertNotSame(Loadout.of(worn).stats(), Loadout.of(worn).stats());
    }

    @Test
    void setBonusNeedsAllThreePieces() {
        var helmet = ItemInstance.plain(TestItems.HELMET);
        var chest = ItemInstance.plain(TestItems.CHESTPLATE);
        var boots = ItemInstance.plain(TestItems.SET_BOOTS);
        var setDefense = TestItems.SET.bonuses().getFirst().value();
        double pieces = value(Loadout.of(List.of(helmet)), Stat.DEFENSE)
            + value(Loadout.of(List.of(chest)), Stat.DEFENSE)
            + value(Loadout.of(List.of(boots)), Stat.DEFENSE);
        assertEquals(pieces + setDefense, value(Loadout.of(List.of(helmet, chest, boots)), Stat.DEFENSE), 1e-9);
        assertEquals(value(Loadout.of(List.of(helmet)), Stat.DEFENSE) + value(Loadout.of(List.of(chest)), Stat.DEFENSE),
            value(Loadout.of(List.of(helmet, chest)), Stat.DEFENSE), 1e-9, "two pieces give no bonus");
    }
}
