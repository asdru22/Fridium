package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.combat.Combo;
import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import io.github.asdru22.fridium.text.TestText;
import io.github.asdru22.fridium.ui.Descriptions;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class ItemTooltipTest {
    /**
     * A hero with no stats: descriptions name each def's own numbers.
     */
    private static final StatsComponent STATS = new StatsComponent();

    @BeforeAll
    static void load() {
        TestText.load();
    }

    private static String describe(StatNode.Type type, double value) {
        return ItemTooltip.describe(new StatNode.Modifier(Stat.DAMAGE, type, value, new Source.Item("test")));
    }

    @Test
    void flatIsSigned() {
        assertEquals("+7 Damage", describe(StatNode.Type.FLAT, 7));
        assertEquals("-2.5 Damage", describe(StatNode.Type.FLAT, -2.5));
    }

    @Test
    void percentIsSignedAndTimesHundred() {
        assertEquals("+40% Damage", describe(StatNode.Type.PERCENT, 0.4));
        assertEquals("-15% Damage", describe(StatNode.Type.PERCENT, -0.15));
        assertEquals("+12.5% Damage", describe(StatNode.Type.PERCENT, 0.125));
    }

    @Test
    void multiplierHasAStar() {
        assertEquals("*1.5 Damage", describe(StatNode.Type.MULTIPLIER, 1.5));
        assertEquals("*2 Damage", describe(StatNode.Type.MULTIPLIER, 2));
    }

    private static String describe(StatNode.Type type, double value, Combo combo) {
        return ItemTooltip.describe(new StatNode.Modifier(Stat.DAMAGE, type, value, new Source.Item("test")), combo);
    }

    @Test
    void comboOfAlikeStrikesShowsDamageTimesStrikes() {
        assertEquals("+11x2 Damage", describe(StatNode.Type.FLAT, 11, Combo.of(0.1f, 100, 100)));
        assertEquals("+5x3 Damage", describe(StatNode.Type.FLAT, 10, Combo.of(0.1f, 50, 50, 50)));
    }

    @Test
    void comboOfDifferentStrikesShowsWeakestToStrongest() {
        assertEquals("+5.5 - +11 Damage", describe(StatNode.Type.FLAT, 11, Combo.of(0.1f, 100, 50, 75)));
    }

    @Test
    void singleStrikeAndNonFlatReadAsUsual() {
        assertEquals("+11 Damage", describe(StatNode.Type.FLAT, 11, Combo.SINGLE));
        assertEquals("+11 Damage", describe(StatNode.Type.FLAT, 11, null));
        assertEquals("+40% Damage", describe(StatNode.Type.PERCENT, 0.4, Combo.of(0.1f, 100, 100)));
    }

    private static InventoryComponent wearing(ItemInstance... items) {
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        for (var item : items) {
            int cell = inventory.firstFree();
            assertTrue(inventory.store(item));
            assertTrue(inventory.move(cell, InventoryComponent.slotCell(item.def().type().slot())));
        }
        return inventory;
    }

    private static List<String> texts(List<ItemTooltip.Line> lines) {
        return lines.stream().map(ItemTooltip.Line::text).toList();
    }

    @Test
    void levelIsDetailOnlyAndRedOnlyAboveTheHeros() {
        var item = ItemInstance.plain(TestItems.HELMET);
        int needed = TestItems.HELMET.level();
        var below = ItemTooltip.of(item, wearing(), STATS, needed - 1, true);
        var at = ItemTooltip.of(item, wearing(), STATS, needed, true);
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, needed, false)).contains("Requires level " + needed));
        assertTrue(below.contains(new ItemTooltip.Line("Requires level " + needed, Palette.DENIED)));
        assertTrue(at.contains(new ItemTooltip.Line("Requires level " + needed, Color.WHITE)));
    }

    @Test
    void detailedAddsEnchantmentDescriptions() {
        var item = ItemInstance.plain(TestItems.CHESTPLATE).withEnchant(new Enchant(Enchantments.PROTECTION, 2));
        var inventory = wearing();
        var brief = texts(ItemTooltip.of(item, inventory, STATS, 0, false));
        var detailed = texts(ItemTooltip.of(item, inventory, STATS, 0, true));
        assertTrue(brief.contains("Protection II"));
        assertTrue(detailed.stream().anyMatch(t -> t.contains(Descriptions.of(Enchantments.PROTECTION.description(2), STATS))));
    }

    @Test
    void artefactDescriptionIsDetailOnly() {
        var item = ItemInstance.plain(TestItems.ORB);
        var description = Descriptions.of(TestItems.ORB.description(), STATS);
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, 0, false)).contains(description));
        assertTrue(texts(ItemTooltip.of(item, wearing(), STATS, 0, true)).contains(description));
    }

    @Test
    void setShowsPiecesWornAndGraysOutUntilComplete() {
        var helmet = ItemInstance.plain(TestItems.HELMET);
        var inventory = wearing(helmet, ItemInstance.plain(TestItems.CHESTPLATE));
        var lines = ItemTooltip.of(helmet, inventory, STATS, 0, true);
        var set = lines.stream().filter(l -> l.text().startsWith("Test set")).findFirst().orElseThrow();
        assertEquals("Test set (2/3)", set.text());
        assertEquals(Palette.LOCKED, set.color());
        var boots = lines.stream().filter(l -> l.text().trim().equals("Test Set Boots")).findFirst().orElseThrow();
        assertEquals(Palette.LOCKED, boots.color());
        var chest = lines.stream().filter(l -> l.text().trim().equals("Test Chestplate")).findFirst().orElseThrow();
        assertEquals(Palette.DETAIL, chest.color());

        var full = wearing(helmet, ItemInstance.plain(TestItems.CHESTPLATE), ItemInstance.plain(TestItems.SET_BOOTS));
        assertNotNull(full.equipped(EquipSlot.BOOTS));
        var complete = ItemTooltip.of(helmet, full, STATS, 0, false).stream()
            .filter(l -> l.text().startsWith("Test set")).findFirst().orElseThrow();
        assertEquals("Test set (3/3)", complete.text());
        assertEquals(Palette.GOLD, complete.color());
    }

    @Test
    void loreIsDetailOnlySplitInItalicLinesAboveTheLevel() {
        var item = ItemInstance.plain(TestItems.HELMET);
        var lines = ItemTooltip.of(item, wearing(), STATS, 0, true);
        int first = lines.indexOf(new ItemTooltip.Line("Forged for tests.", Palette.LORE, 1, true));
        assertTrue(first >= 0);
        assertEquals(new ItemTooltip.Line("Never worn.", Palette.LORE, 1, true), lines.get(first + 1));
        assertTrue(first < texts(lines).indexOf("Requires level " + TestItems.HELMET.level()));
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, 0, false)).contains("Never worn."));
    }

    @Test
    void priceIsDetailOnly() {
        var item = ItemInstance.plain(TestItems.HELMET);
        var price = ItemTooltip.sellText(TestItems.HELMET);
        assertEquals("Sells for " + TestItems.HELMET.value() + " coins", price);
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, 0, false)).contains(price));
        assertTrue(texts(ItemTooltip.of(item, wearing(), STATS, 0, true)).contains(price));
    }
}
