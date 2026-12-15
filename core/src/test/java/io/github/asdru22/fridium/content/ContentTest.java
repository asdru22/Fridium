package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.*;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ContentTest {
    private static final Path SOURCES = Path.of("src/main/java/io/github/asdru22/fridium");

    @Test
    void everyHeroClassHasADefinition() {
        for (var heroClass : HeroClass.values()) assertEquals(heroClass, Heroes.of(heroClass).heroClass());
    }

    @Test
    void idsFromTheNetworkFindTheirDefinitions() {
        for (var enemy : Enemies.all()) assertSame(enemy, Enemies.byId(enemy.id()));
        for (var item : Items.all()) assertSame(item, Items.get(item.id()));
        assertThrows(IllegalArgumentException.class, () -> Enemies.byId("no-such-enemy"));
        assertThrows(IllegalArgumentException.class, () -> Items.get("no-such-item"));
    }

    @Test
    void enchantmentsHaveUniqueIdsAndWorkAtEveryLevel() {
        var ids = new java.util.HashSet<String>();
        for (var e : Enchantments.all()) {
            assertTrue(ids.add(e.id()), "duplicate " + e.id());
            assertSame(e, Enchantments.get(e.id()));
            assertTrue(e.maxLevel() >= 1, e.id());
            for (int level = 1; level <= e.maxLevel(); level++) {
                assertNotNull(e.bonuses(level), e.id());
                assertNotNull(e.perks(level), e.id());
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Enchantments.get("no-such-enchantment"));
    }

    @Test
    void enchantmentCompatibilityIsSymmetricAndNeverExcludesItself() {
        for (var a : Enchantments.all()) {
            assertTrue(Enchantments.compatible(a, a), a.id());
            for (var b : Enchantments.all())
                assertEquals(Enchantments.compatible(a, b), Enchantments.compatible(b, a), a.id() + " " + b.id());
        }
        assertFalse(Enchantments.compatible(Enchantments.PROTECTION, Enchantments.THORNS));
    }

    /**
     * A set's bonus needs all its pieces worn at once, so it must have exactly one per armor slot.
     */
    @Test
    void everySetHasOnePiecePerArmorSlot() {
        for (var set : ArmorSets.all()) {
            var slots = Items.all().stream().filter(item -> item.set() == set).map(item -> item.type().slot).toList();
            assertEquals(ArmorSetDef.PIECES, slots.size(), set.id());
            assertEquals(Set.of(EquipSlot.HELMET, EquipSlot.CHESTPLATE, EquipSlot.BOOTS), Set.copyOf(slots), set.id());
        }
    }

    @Test
    void everyItemHasARarity() {
        for (var item : Items.all()) assertNotNull(item.rarity(), item.id());
    }

    @Test
    void onlyWeaponSlotItemsShapeMeleeAttacks() {
        for (var item : Items.all()) {
            if (item.shape() != null) assertEquals(EquipSlot.WEAPON, item.type().slot, item.id());
        }
        assertNull(ArcherWeapons.BOW.shape(), "a bow shoots, it does not swing");
        assertNotNull(WarriorWeapons.SPEAR.shape());
    }

    /**
     * An item in a group class that {@link Items} does not list would exist but never reach the network or the
     * starting inventory.
     */
    @Test
    void everyItemConstantIsRegistered() throws IllegalAccessException {
        int found = 0;
        for (var group : List.of(WarriorWeapons.class, ArcherWeapons.class, Helmets.class, Chestplates.class, Boots.class,
            Artefacts.class)) {
            for (var field : group.getDeclaredFields()) {
                if (field.getType() != ItemDef.class) continue;
                var item = (ItemDef) field.get(null);
                assertSame(item, Items.get(item.id()), group.getSimpleName() + "." + field.getName());
                found++;
            }
        }
        assertEquals(Items.all().size(), found, "an item is listed in Items but not in a group, or the reverse");
    }

    @Test
    void itemsComeInTypeOrder() {
        var all = Items.all();
        for (int i = 1; i < all.size(); i++)
            assertTrue(all.get(i - 1).type().compareTo(all.get(i).type()) <= 0, all.get(i).id());
    }

    @Test
    void itemStatsAreFreshEachCall() {
        assertNotSame(Artefacts.AMULET.stats(), Artefacts.AMULET.stats());
        assertEquals(2, Artefacts.AMULET.stats().modifiers().size());
    }

    /**
     * Definitions and sprite names are read by the server too, so they must not pull in anything that draws, or in
     * the systems and screens that use them.
     */
    @Test
    void contentAndSpriteNamesStayFreeOfDrawingAndSystems() throws IOException {
        var forbidden = List.of("import com.badlogic.gdx.graphics", "import io.github.asdru22.fridium.systems.",
            "import io.github.asdru22.fridium.screens.", "import io.github.asdru22.fridium.client.",
            "import io.github.asdru22.fridium.server.");
        for (var folder : List.of("content", "sprites")) {
            try (Stream<Path> files = Files.walk(SOURCES.resolve(folder))) {
                for (var file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                    for (var line : Files.readAllLines(file))
                        for (var bad : forbidden)
                            assertFalse(line.startsWith(bad), file + " must not have: " + line);
                }
            }
        }
    }

    @Test
    void directionalBlocksComeBackAfterAFullTurn() {
        for (var block : Blocks.all()) {
            assertSame(block, Blocks.inView(block, 4), block.id());
            for (int q = 0; q < 4; q++) {
                var look = Blocks.inView(block, q);
                assertEquals(block.height(), look.height(), block.id() + " turned " + q);
                assertEquals(block.solid(), look.solid(), block.id() + " turned " + q);
            }
        }
        assertSame(Blocks.BRIDGE_WE, Blocks.inView(Blocks.BRIDGE_NS, 1));
        assertSame(Blocks.GRASS_PATH_NW, Blocks.inView(Blocks.GRASS_PATH_NE, 1));
        assertSame(Blocks.GRASS_PATH_ESW, Blocks.inView(Blocks.GRASS_PATH_NSW, 1));
        assertSame(Blocks.GRASS_PATH_CROSS, Blocks.inView(Blocks.GRASS_PATH_CROSS, 1));
        assertSame(Blocks.GRASS_PATH_SE, Blocks.inView(Blocks.GRASS_PATH_NE, -1));
    }
}
