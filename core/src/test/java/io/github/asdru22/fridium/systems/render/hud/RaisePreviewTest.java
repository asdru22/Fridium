package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.text.TestText;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RaisePreviewTest {
    private static final String WEAPON = "Abilities, artefacts and totems grow too";

    @BeforeAll
    static void load() {
        TestText.load();
    }

    private static List<String> preview(ItemInstance item, int to) {
        return RaisePreview.of(item, to, new StatsComponent()).stream().map(ItemTooltip.Line::text).toList();
    }

    private static String grown(double value, double times) {
        return ItemTooltip.number(value * times);
    }

    @Test
    void aStatThatGrowsShowsBeforeAndAfterAndOthersDoNot() {
        assertEquals(List.of("+10 Damage > +" + grown(10, ItemGrowth.damage(4)) + " Damage", WEAPON),
            preview(ItemInstance.plain(TestItems.SWORD), 4), "not its range");
        assertEquals(List.of("+" + grown(25, ItemGrowth.health(2)) + " Max health > +" + grown(25, ItemGrowth.health(3))
            + " Max health"), preview(ItemInstance.plain(TestItems.CHESTPLATE, 2), 3));
    }

    /**
     * Their damage follows the level of the worn weapon, which no number of its own tells.
     */
    @Test
    void onlyAWeaponSaysThatItStrengthensMoreThanItself() {
        for (var weapon : List.of(TestItems.SWORD, TestItems.SPEAR, TestItems.BOW))
            assertTrue(preview(ItemInstance.plain(weapon), 2).contains(WEAPON), weapon.id());
        for (var other : List.of(TestItems.HELMET, TestItems.CHESTPLATE, TestItems.BOOTS, TestItems.AMULET, TestItems.ORB))
            assertFalse(preview(ItemInstance.plain(other), 2).contains(WEAPON), other.id());
    }

    @Test
    void anItemWithNothingThatGrowsShowsNothing() {
        assertEquals(List.of(), preview(ItemInstance.plain(TestItems.BOOTS), 9));
    }

    /**
     * The orb heals more, but its text names only what stays the same.
     */
    @Test
    void aTextWhoseNumbersStayTheSameIsLeftOut() {
        assertEquals(List.of(), preview(ItemInstance.plain(TestItems.ORB), 9));
    }

    @Test
    void anEnchantmentShowsItsTextWithTheNumbersThatGrow() {
        var item = ItemInstance.plain(TestItems.BOOTS).withEnchant(new Enchant(Enchantments.EVASION, 1));
        assertEquals(List.of(), preview(item, 9), "a chance never grows");
        var sword = ItemInstance.plain(TestItems.SWORD).withEnchant(new Enchant(Enchantments.LEECH, 2));
        assertEquals("Leech II: Heals 2 > " + Numbers.compact(2 * ItemGrowth.health(3)) + " health on each weapon hit",
            preview(sword, 3).getLast());
    }
}
