package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.HeroClass;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
    void onlyWeaponSlotItemsShapeMeleeAttacks() {
        for (var item : Items.all()) {
            if (item.shape() != null) assertEquals(EquipSlot.WEAPON, item.type().slot, item.id());
        }
        assertNull(Items.BOW.shape(), "a bow shoots, it does not swing");
        assertNotNull(Items.SPEAR.shape());
    }

    @Test
    void itemStatsAreFreshEachCall() {
        assertNotSame(Items.AMULET.stats(), Items.AMULET.stats());
        assertEquals(2, Items.AMULET.stats().modifiers().size());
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
}
