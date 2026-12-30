package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class LevelFormatTest {
    @Test
    void testRoomSurvivesARoundTrip() {
        var level = Level.testRoom();
        for (var text : List.of(LevelFormat.write(level), LevelFormat.writeCompact(level))) {
            var read = LevelFormat.read(text);
            assertEquals(level.width(), read.width());
            assertEquals(level.height(), read.height());
            for (int f = 0; f < level.width(); f++) {
                for (int g = 0; g < level.height(); g++) {
                    assertEquals(level.column(f, g), read.column(f, g), f + "," + g);
                    assertEquals(level.top(f, g), read.top(f, g));
                    assertEquals(level.closed(f, g), read.closed(f, g));
                }
            }
            assertEquals(level.markers(), read.markers());
            assertEquals(level.props(), read.props());
            assertEquals(level.pool(Level.PARSED_POOL).entries(), read.pool(Level.PARSED_POOL).entries());
        }
    }

    @Test
    void aMapKeepsWhereItMayGoInARun() {
        var level = Level.builder(1, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).build();
        var placed = new RoomPlacement(RoomPlacement.Slot.BOSS, 2, RoomPlacement.NO_LIMIT, 3);
        assertEquals(Optional.of(placed), LevelFormat.placement(LevelFormat.write(level, placed)));
        assertEquals(Optional.empty(), LevelFormat.placement(LevelFormat.write(level)));
        assertEquals(1, LevelFormat.read(LevelFormat.write(level, placed)).width());
    }

    @Test
    void anOlderMapForARoomThatIsGeneratedNowReadsAsGoingNowhere() {
        for (var old : List.of("{\"depth\": 4}", "{\"depth\": 0}",
            "{\"room\": {\"slot\": \"spine\", \"from\": 1, \"to\": 3, \"weight\": 1}}",
            "{\"room\": {\"slot\": \"branch\", \"from\": 2, \"to\": 0, \"weight\": 5}}",
            "{\"room\": {\"slot\": \"any\"}}"))
            assertEquals(Optional.empty(), LevelFormat.placement(old), old);
        assertThrows(IllegalArgumentException.class,
            () -> LevelFormat.placement("{\"room\": {\"slot\": \"attic\"}}"));
    }

    @Test
    void anOlderMapStillOpensAndLosesItsBlockWhenSavedAgain() {
        var level = Level.testRoom();
        var old = LevelFormat.write(level, new RoomPlacement(RoomPlacement.Slot.BOSS, 1, 3, 1))
            .replace("\"boss\"", "\"any\"");
        assertTrue(old.contains("\"any\""), old);
        var opened = LevelFormat.read(old);
        assertEquals(LevelFormat.writeCompact(level), LevelFormat.writeCompact(opened));
        var saved = LevelFormat.write(opened, LevelFormat.placement(old).orElse(null));
        assertFalse(saved.contains("slot"), saved);
        assertEquals(LevelFormat.write(level), saved);
    }

    @Test
    void turnedPropsKeepTheirTurnAndOthersNeverTurn() {
        var level = Level.builder(3, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).column(1, 0, Blocks.stack(Blocks.GRASS))
            .column(2, 0, Blocks.stack(Blocks.GRASS))
            .mark(new Marker(MarkerKind.HERO, 2, 0))
            .place(new PlacedProp(Props.DOOR, 0, 0, Level.PARSED_DOOR, 3))
            .place(new PlacedProp(Props.CHEST, 1, 0, null, 2))
            .build();
        var text = LevelFormat.writeCompact(level);
        assertEquals(1, text.split("\"turn\"").length - 1, text);
        var read = LevelFormat.read(text);
        assertEquals(level.markers(), read.markers());
        assertEquals(level.props(), read.props());
        assertEquals(3, read.props(Props.DOOR).getFirst().turn());
        assertEquals(0, read.props(Props.CHEST).getFirst().turn());
    }

    @Test
    void whatIsPlacedWritesWhatItNamesUnderItsKeyOnly() {
        var level = Level.parse("PDO");
        var text = LevelFormat.writeCompact(level);
        assertTrue(text.contains("\"to\":\"" + Level.PARSED_DOOR + "\""), text);
        assertTrue(text.contains("\"pool\":\"" + Level.PARSED_POOL + "\""), text);
        assertFalse(text.substring(text.indexOf("\"markers\"")).contains("null"), text);
        assertEquals(level.markers(), LevelFormat.read(text).markers());
        assertEquals(level.props(), LevelFormat.read(text).props());
        // A key belonging to another kind's ref is ignored, not taken as this kind's.
        var read = LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["", "grass"], "rows": [[1]],
             "markers": [{"kind": "hero", "f": 0, "g": 0, "pool": null, "to": "cave"}]}""");
        assertEquals(List.of(new Marker(MarkerKind.HERO, 0, 0)), read.markers());
    }

    /**
     * A map from before props had a list of their own, of every format there was: chests, doors, campfires and NPCs were
     * markers. They read as the same things, turned the same way, and are saved as props.
     */
    @Test
    void anOldMapsMarkersOfPropsReadAsProps() {
        for (var format : List.of("", "\"format\": 1, ", "\"format\": 2, ", "\"format\": 3, ")) {
            var level = LevelFormat.read("{" + format + """
                "width": 6, "height": 1, "tiles": ["grass"], "rows": ["000000"],
                 "markers": [{"kind": "hero", "f": 0, "g": 0}, {"kind": "door", "f": 1, "g": 0, "to": "main", "turn": 3},
                  {"kind": "chest", "f": 2, "g": 0}, {"kind": "chest", "f": 3, "g": 0, "table": "armor"},
                  {"kind": "npc", "f": 4, "g": 0, "npc": "merchant"}, {"kind": "campfire", "f": 5, "g": 0}]}""");
            assertEquals(List.of(new Marker(MarkerKind.HERO, 0, 0)), level.markers(), format);
            assertEquals(List.of(new PlacedProp(Props.DOOR, 1, 0, "main", 3), new PlacedProp(Props.CHEST, 2, 0),
                new PlacedProp(Props.CHEST, 3, 0, "armor"), new PlacedProp(Props.NPC, 4, 0, Npcs.MERCHANT.id()),
                new PlacedProp(Props.CAMPFIRE, 5, 0)), level.props(), format);
            var saved = LevelFormat.write(level);
            assertEquals(level.props(), LevelFormat.read(saved).props(), format);
            assertEquals(saved, LevelFormat.write(LevelFormat.read(saved)), format);
        }
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"format": 4, "width": 1, "height": 1, "tiles": ["grass"], "rows": ["0"],
             "markers": [{"kind": "campfire", "f": 0, "g": 0}]}"""), "gone since");
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"format": 4, "width": 1, "height": 1, "tiles": ["grass"], "rows": ["0"],
             "props": [{"prop": "grave", "f": 0, "g": 0}]}"""), "no map places a grave");
    }

    @Test
    void npcsNameWhoTheyAreAndMustBeKnown() {
        var level = Level.builder(1, 1).column(0, 0, Blocks.stack(Blocks.GRASS))
            .place(new PlacedProp(Props.NPC, 0, 0, Npcs.MERCHANT.id()))
            .build();
        var text = LevelFormat.writeCompact(level);
        assertTrue(text.contains("\"npc\":\"merchant\""), text);
        assertEquals(level.props(), LevelFormat.read(text).props());
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read(text.replace("merchant", "nobody")));
    }

    @Test
    void chestsAndItemsNameWhatTheyHoldAndWriteNothingForTheUsual() {
        var usual = Level.builder(2, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).column(1, 0, Blocks.stack(Blocks.GRASS))
            .place(new PlacedProp(Props.CHEST, 0, 0))
            .mark(new Marker(MarkerKind.ITEM, 1, 0))
            .build();
        var text = LevelFormat.writeCompact(usual);
        assertFalse(text.contains("table") || text.contains("\"item\":"), text);
        var read = LevelFormat.read(text);
        assertEquals(LootTables.CHEST_ID, read.props(Props.CHEST).getFirst().ref());
        assertEquals(PaladinWeapons.DULL_SWORD.id(), read.markers(MarkerKind.ITEM).getFirst().ref());

        var named = Level.builder(2, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).column(1, 0, Blocks.stack(Blocks.GRASS))
            .place(new PlacedProp(Props.CHEST, 0, 0, "armor"))
            .mark(new Marker(MarkerKind.ITEM, 1, 0, PaladinWeapons.SPEAR.id()))
            .build();
        assertEquals(named.markers(), LevelFormat.read(LevelFormat.write(named)).markers());
        assertEquals(named.props(), LevelFormat.read(LevelFormat.write(named)).props());

        assertThrows(IllegalArgumentException.class, () -> new PlacedProp(Props.CHEST, 0, 0, "no-such-table"));
        assertThrows(IllegalArgumentException.class, () -> new Marker(MarkerKind.ITEM, 0, 0, "no-such-item"));
    }

    @Test
    void plantsSurviveARoundTripWithoutChangingTheGround() {
        var level = Level.builder(3, 1).column(0, 0, Blocks.stack(Blocks.GRASS, Blocks.TALL_GRASS))
            .column(1, 0, List.of(Blocks.GRASS_PATH.state("we"), Blocks.SHRUB.state()))
            .column(2, 0, Blocks.stack(Blocks.DIRT, Blocks.HALF_GRASS, Blocks.BUSH)).build();
        var text = LevelFormat.write(level);
        assertTrue(text.contains("\"grass tall_grass\""), text);
        assertFalse(text.contains("deco"), text);
        var read = LevelFormat.read(text);
        for (int f = 0; f < 3; f++) {
            assertEquals(level.column(f, 0), read.column(f, 0));
            assertFalse(read.closed(f, 0));
            assertEquals(f == 2 ? 1.5f : Level.FLOOR_H, read.top(f, 0));
        }
    }

    /**
     * A map from before bushes were blocks, of every format there was, by the row as written highest g first.
     */
    @Test
    void anOldMapsDecorationsReadAsBlocksOnTopOfTheirStacks() {
        for (var format : List.of("", "\"format\": 1, ", "\"format\": 2, ")) {
            var level = LevelFormat.read("{" + format + """
                "width": 2, "height": 2, "tiles": ["", "grass", "dirt half_grass"], "rows": ["12", "01"],
                 "decos": ["", "grass", "shrub", "bush"], "decoRows": ["12", "03"]}""");
            assertEquals(Blocks.stack(Blocks.GRASS, Blocks.TALL_GRASS), level.column(0, 1), format);
            assertEquals(Blocks.stack(Blocks.DIRT, Blocks.HALF_GRASS, Blocks.SHRUB), level.column(1, 1), format);
            assertEquals(List.of(), level.column(0, 0), format);
            assertEquals(Blocks.stack(Blocks.GRASS, Blocks.BUSH), level.column(1, 0), format);
            var saved = LevelFormat.write(level);
            assertEquals(saved, LevelFormat.write(LevelFormat.read(saved)), format);
        }
        var none = LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": ["0"], "decos": null, "decoRows": null}""");
        assertEquals(Blocks.stack(Blocks.GRASS), none.column(0, 0));
    }

    /**
     * A map from before blocks had shapes: its pillars and castle walls closed their tiles by themselves.
     */
    @Test
    void anOldMapGetsBarriersOnItsWalls() {
        var level = LevelFormat.read("""
            {"width": 4, "height": 1, "tiles": ["castle_floor", "castle_floor castle_wall castle_wall",
             "castle_floor pillar", "castle_floor pillar barrier"], "rows": [[0, 1, 2, 3]]}""");
        assertEquals(Blocks.stack(Blocks.CASTLE_FLOOR), level.column(0, 0));
        assertEquals(Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.WALL, Blocks.WALL, Blocks.BARRIER), level.column(1, 0));
        assertEquals(Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.PILLAR, Blocks.BARRIER), level.column(2, 0));
        assertEquals(Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.PILLAR, Blocks.BARRIER), level.column(3, 0));
        for (int f = 1; f < 4; f++) assertTrue(level.closed(f, 0));

        var now = Level.builder(2, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).column(1, 0, Blocks.stack(Blocks.GRASS, Blocks.PILLAR))
            .build();
        assertEquals(now.column(1, 0), LevelFormat.read(LevelFormat.write(now)).column(1, 0), "one saved today is as saved");
    }

    /**
     * A map from before blocks had variants, with and without shapes: each path and bridge was a block of its own.
     */
    @Test
    void everyOldPathAndBridgeReadsAsItsVariant() {
        var now = Map.ofEntries(Map.entry("grass_path_n", "grass_path[n]"), Map.entry("grass_path_e", "grass_path[e]"),
            Map.entry("grass_path_s", "grass_path[s]"), Map.entry("grass_path_w", "grass_path[w]"),
            Map.entry("grass_path_ne", "grass_path[ne]"), Map.entry("grass_path_ns", "grass_path[ns]"),
            Map.entry("grass_path_nw", "grass_path[nw]"), Map.entry("grass_path_se", "grass_path[se]"),
            Map.entry("grass_path_sw", "grass_path[sw]"), Map.entry("grass_path_we", "grass_path[we]"),
            Map.entry("grass_path_nes", "grass_path[nes]"), Map.entry("grass_path_new", "grass_path[new]"),
            Map.entry("grass_path_nsw", "grass_path[nsw]"), Map.entry("grass_path_esw", "grass_path[esw]"),
            Map.entry("grass_path_cross", "grass_path[nesw]"),
            Map.entry("bridge_ns", "bridge[ns]"), Map.entry("bridge_we", "bridge[we]"));
        now.forEach((was, is) -> {
            for (var format : List.of("", "\"format\": 1, ")) {
                var level = LevelFormat.read("{" + format
                    + "\"width\": 1, \"height\": 1, \"tiles\": [\"dirt " + was + "\"], \"rows\": [[0]]}");
                assertEquals(List.of(Blocks.DIRT.state(), Blocks.state(is)), level.column(0, 0), was);
                var saved = LevelFormat.write(level);
                assertTrue(saved.contains("\"dirt " + is + "\""), saved);
                assertEquals(level.column(0, 0), LevelFormat.read(saved).column(0, 0), is);
            }
        });
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"format": 2, "width": 1, "height": 1, "tiles": ["bridge_ns"], "rows": [[0]]}"""), "gone since");
    }

    @Test
    void parsedTilesKeepTheirHeights() {
        var level = Level.parse("#.1a", "P..b");
        assertFalse(level.closed(0, 1));
        assertEquals(Level.FLOOR_H + Level.WALL_BLOCKS, level.top(0, 1));
        assertEquals(Level.FLOOR_H, level.top(1, 1));
        assertEquals(Level.FLOOR_H + 1, level.top(2, 1));
        assertEquals(Level.FLOOR_H + 0.5f, level.top(3, 1));
        assertEquals(Level.FLOOR_H + 1.5f, level.top(3, 0));
        assertEquals(Blocks.stack(Blocks.DIRT, Blocks.HALF_GRASS), level.column(3, 1));
        assertEquals(1.5f, level.maxBlocks());
    }

    @Test
    void nobodyStandsOverAHole() {
        var level = LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": [[1, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}]}""");
        assertFalse(level.closed(0, 0));
        assertTrue(level.closed(1, 0));
        assertEquals(0, level.top(1, 0));
    }

    @Test
    void badMapsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("not json"));
        // No hero spawn is fine: heroes then stand on the first floor tile.
        assertEquals(1, LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": [[0]]}""").spawns().size);
        // A mob marker naming a pool the level lacks.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["grass"], "rows": [[0, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}, {"kind": "mob", "f": 1, "g": 0, "pool": "nope"}]}"""));
        // Something on a half block.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["half_grass grass"], "rows": [[0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["lava"], "rows": [[0]], "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        // A number missing from the palette.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": [[3]], "markers": [{"kind": "hero", "f": 0, "g": 0}]}"""));
        // Decorations of an older map: an unknown one, too few rows, one over a hole.
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": ["0"], "decos": ["dirt"], "decoRows": ["0"]}"""));
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 1, "height": 1, "tiles": ["grass"], "rows": ["0"], "decos": ["bush"], "decoRows": []}"""));
        assertThrows(IllegalArgumentException.class, () -> LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": [[1, 0]],
             "markers": [{"kind": "hero", "f": 0, "g": 0}], "decos": ["", "bush"], "decoRows": [[0, 1]]}"""));
    }

    @Test
    void rowsAreWrittenAsOneCharacterPerCellOneRowPerLine() {
        var level = Level.parse("#.", "P.");
        var text = LevelFormat.write(level);
        assertTrue(text.matches("(?s).*\"rows\": \\[\n\t\"21\",\n\t\"11\"\n\\].*"), text);
        assertTrue(LevelFormat.writeCompact(level).contains("\"rows\":[\"21\",\"11\"]"));
    }

    @Test
    void numberRowsStillRead() {
        var old = LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": [[1, 1]],
             "decos": ["", "shrub"], "decoRows": [[0, 1]]}""");
        var now = LevelFormat.read("""
            {"width": 2, "height": 1, "tiles": ["", "grass"], "rows": ["11"],
             "decos": ["", "shrub"], "decoRows": ["01"]}""");
        assertEquals(LevelFormat.writeCompact(now), LevelFormat.writeCompact(old));
        assertEquals(Blocks.stack(Blocks.GRASS, Blocks.SHRUB), old.column(1, 0));
    }

    @Test
    void moreKindsThanCharactersTakeTwoPerCell() {
        // 64 different stacks of six blocks, plus the hole the palette always starts with.
        var builder = Level.builder(64, 1);
        for (int f = 0; f < 64; f++) {
            var stack = new ArrayList<BlockState>();
            for (int bit = 0; bit < 6; bit++) stack.add((f >> bit & 1) == 0 ? Blocks.GRASS.state() : Blocks.DIRT.state());
            builder.column(f, 0, stack);
        }
        var level = builder.build();
        var text = LevelFormat.writeCompact(level);
        assertTrue(text.contains("\"rows\":[\"01020304"), text);
        assertTrue(text.contains("101112\"]"), text);
        var read = LevelFormat.read(text);
        for (int f = 0; f < 64; f++) assertEquals(level.column(f, 0), read.column(f, 0), "f " + f);
    }

    @Test
    void badRowsAreRefusedNamingTheRow() {
        for (var row : List.of("\"1!\"", "\"19\"", "\"111\"", "[1]", "null")) {
            var text = "{\"width\": 2, \"height\": 2, \"tiles\": [\"\", \"grass\"], \"rows\": [\"11\", " + row + "]}";
            var error = assertThrows(IllegalArgumentException.class, () -> LevelFormat.read(text), row);
            assertTrue(error.getMessage().startsWith("Level row 1"), error.getMessage());
        }
    }

    @Test
    void poolsRollTheirMobsByWeight() {
        var pool = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 3)));
        var rng = new SplittableRandom(1);
        for (int i = 0; i < 10; i++) assertSame(Enemies.ORC, pool.roll(rng));
        assertThrows(IllegalArgumentException.class, () -> new SpawnPool("empty", List.of()));
    }
}
