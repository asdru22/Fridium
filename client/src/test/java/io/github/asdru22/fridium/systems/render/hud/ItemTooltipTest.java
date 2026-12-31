package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.sprites.Sprites;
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
    void theTypesLineNamesTheLevelInDetailOnly() {
        var item = ItemInstance.plain(TestItems.HELMET, 7);
        assertEquals(new ItemTooltip.Line("Helmet", Palette.LOCKED), ItemTooltip.of(item, wearing(), STATS, false).get(1));
        assertEquals(new ItemTooltip.Line("Level 7 Helmet", Palette.LOCKED), ItemTooltip.of(item, wearing(), STATS, true).get(1));
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, false)).stream().anyMatch(t -> t.contains("Level")));
    }

    @Test
    void statsEnchantmentsAndArtefactsShowTheirNumbersAtTheItemsLevel() {
        var sword = texts(ItemTooltip.of(ItemInstance.plain(TestItems.SWORD, 3), wearing(), STATS, false));
        assertTrue(sword.contains("+11.66 Damage"), "10 x 1.08^2: " + sword);
        assertTrue(sword.contains("+1.5 Range"), "ranges do not grow: " + sword);
        var plate = ItemInstance.plain(TestItems.CHESTPLATE, 2).withEnchant(new Enchant(Enchantments.THORNS, 1))
            .withEnchant(new Enchant(Enchantments.GROWTH, 2));
        var worn = texts(ItemTooltip.of(plate, wearing(), STATS, true));
        assertTrue(worn.contains("+27.5 Max health"), "25 x 1.1: " + worn);
        assertTrue(worn.contains("+4 Defense"), worn.toString());
        for (var enchant : plate.enchants())
            assertTrue(worn.contains("  " + Descriptions.of(enchant.def().description(enchant.level(), 2), STATS)), worn.toString());
        assertTrue(worn.stream().anyMatch(t -> t.contains("+22 max health")), "20 x 1.1: " + worn);
        var charm = texts(ItemTooltip.of(ItemInstance.plain(Artefacts.MENDING_CHARM, 2), wearing(), STATS, true));
        assertTrue(charm.contains(Descriptions.of(Artefacts.MENDING_CHARM.description(2), STATS)), charm.toString());
    }

    @Test
    void detailedAddsEnchantmentDescriptions() {
        var item = ItemInstance.plain(TestItems.CHESTPLATE).withEnchant(new Enchant(Enchantments.PROTECTION, 2));
        var inventory = wearing();
        var brief = texts(ItemTooltip.of(item, inventory, STATS, false));
        var detailed = texts(ItemTooltip.of(item, inventory, STATS, true));
        assertTrue(brief.contains("Protection II"));
        assertTrue(detailed.stream().anyMatch(t -> t.contains(Descriptions.of(Enchantments.PROTECTION.description(2, 1), STATS))));
    }

    @Test
    void anyItemMaySayWhatItsPerksDoAtItsLevelInDetail() {
        var item = ItemInstance.plain(ItemDef.builder("test_thorny_sword").sprite(Sprites.MISSING_ITEM).type(ItemType.SWORD)
            .rarity(Rarity.EPIC).perks(level -> List.of(new Thorns(10 * level))).described().build(), 3);
        assertTrue(texts(ItemTooltip.of(item, wearing(), STATS, true)).contains("Deals 30 back."));
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, false)).contains("Deals 30 back."));
    }

    @Test
    void artefactDescriptionIsDetailOnly() {
        var item = ItemInstance.plain(TestItems.ORB);
        var description = Descriptions.of(TestItems.ORB.description(1), STATS);
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, false)).contains(description));
        assertTrue(texts(ItemTooltip.of(item, wearing(), STATS, true)).contains(description));
    }

    @Test
    void setShowsPiecesWornAndGraysOutUntilComplete() {
        var helmet = ItemInstance.plain(TestItems.HELMET);
        var inventory = wearing(helmet, ItemInstance.plain(TestItems.CHESTPLATE));
        var lines = ItemTooltip.of(helmet, inventory, STATS, true);
        var set = lines.stream().filter(l -> l.text().startsWith("Test set")).findFirst().orElseThrow();
        assertEquals("Test set (2/3)", set.text());
        assertEquals(Palette.LOCKED, set.color());
        var boots = lines.stream().filter(l -> l.text().trim().equals("Test Set Boots")).findFirst().orElseThrow();
        assertEquals(Palette.LOCKED, boots.color());
        var chest = lines.stream().filter(l -> l.text().trim().equals("Test Chestplate")).findFirst().orElseThrow();
        assertEquals(Palette.DETAIL, chest.color());

        var full = wearing(helmet, ItemInstance.plain(TestItems.CHESTPLATE), ItemInstance.plain(TestItems.SET_BOOTS));
        assertNotNull(full.equipped(EquipSlot.BOOTS));
        var complete = ItemTooltip.of(helmet, full, STATS, false).stream()
            .filter(l -> l.text().startsWith("Test set")).findFirst().orElseThrow();
        assertEquals("Test set (3/3)", complete.text());
        assertEquals(Palette.GOLD, complete.color());
    }

    @Test
    void loreIsDetailOnlySplitInItalicLinesAboveThePrice() {
        var item = ItemInstance.plain(TestItems.HELMET);
        var lines = ItemTooltip.of(item, wearing(), STATS, true);
        int first = lines.indexOf(new ItemTooltip.Line("Forged for tests.", Palette.LORE, 1, true));
        assertTrue(first >= 0);
        assertEquals(new ItemTooltip.Line("Never worn.", Palette.LORE, 1, true), lines.get(first + 1));
        assertTrue(first < texts(lines).indexOf(ItemTooltip.sellText(TestItems.HELMET)));
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, false)).contains("Never worn."));
    }

    @Test
    void priceIsDetailOnly() {
        var item = ItemInstance.plain(TestItems.HELMET);
        var price = ItemTooltip.sellText(TestItems.HELMET);
        assertEquals("Sells for " + TestItems.HELMET.value() + " \uE000", price);
        assertFalse(texts(ItemTooltip.of(item, wearing(), STATS, false)).contains(price));
        assertTrue(texts(ItemTooltip.of(item, wearing(), STATS, true)).contains(price));
    }
}
