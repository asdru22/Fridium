package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PropToolTest {
    /**
     * The top of a tile of the new map's floor.
     */
    private static final int F = 12, G = 13;

    /**
     * Tools draw with sprites only when asked for a picture, so these have none.
     */
    private static final PlacedLooks UNDRAWN = new PlacedLooks(null, null);

    @Test
    void everyPropMapsPlaceIsPutDownPickedAndTakenAway() {
        for (var prop : Props.placeable()) {
            var map = EditorMap.blank();
            var tool = new PropTool(prop, UNDRAWN);
            var chosen = new EditorSession(map, List.of(), null).chosen();
            var hit = new BlockPicker.Hit(F, G, 0, BlockPicker.Face.TOP);
            var target = new Tool.Target(hit, F, G, chosen, 3, 0);
            assertFalse(tool.shows(map, hit), prop.id());
            assertTrue(tool.apply(map, target), prop.id());
            assertEquals(new PlacedProp(prop, F, G, chosen.get(prop.placing().ref()), 3), map.thing(F, G));
            assertFalse(tool.apply(map, target), "it is there already: " + prop);
            assertTrue(tool.shows(map, hit), prop.id());
            assertEquals(1, map.toLevel().props(prop).size());
            assertTrue(tool.erase(map, target), prop.id());
            assertNull(map.thing(F, G), prop.id());
        }
    }

    @Test
    void aPropReplacesTheMarkerOnItsTile() {
        var map = EditorMap.blank();
        map.put(new Marker(MarkerKind.HERO, F, G));
        var hit = new BlockPicker.Hit(F, G, 0, BlockPicker.Face.TOP);
        new PropTool(Props.CAMPFIRE, UNDRAWN).apply(map, new Tool.Target(hit, F, G, Map.of(), 0, 0));
        assertEquals(List.of(new PlacedProp(Props.CAMPFIRE, F, G)), List.copyOf(map.things()));
    }
}
