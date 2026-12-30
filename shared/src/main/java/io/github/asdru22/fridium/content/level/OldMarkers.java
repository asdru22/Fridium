package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.utils.JsonValue;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The markers of a map written before {@link #PROPS} that stood for what is a {@link PlacedProp prop} now: listed among
 * all others, with the {@code kind} they were.
 */
final class OldMarkers {
    /**
     * From which {@link LevelFormat#FORMAT} on they are a list of their own.
     */
    private static final int PROPS = 4;
    /**
     * The prop each of them is now, by the kind it was.
     */
    private static final Map<String, PropDef> NOW = Map.of("chest", Props.CHEST, "door", Props.DOOR, "npc", Props.NPC,
        "campfire", Props.CAMPFIRE);

    private OldMarkers() {
    }

    /**
     * Whether a marker of {@code kind} in a map of {@code format} is read by {@link #props}, and no marker any more.
     */
    static boolean prop(String kind, int format) {
        return format < PROPS && kind != null && NOW.containsKey(kind);
    }

    /**
     * The props among the markers of the map {@code root} of {@code format}, in their order.
     *
     * @throws IllegalArgumentException if one names what it may not
     */
    static List<PlacedProp> props(JsonValue root, int format) {
        var props = new ArrayList<PlacedProp>();
        var markers = root.get("markers");
        if (markers == null) return props;
        for (var marker : markers) {
            var kind = marker.getString("kind", null);
            if (!prop(kind, format)) continue;
            var prop = NOW.get(kind);
            var key = prop.placing().ref().key;
            props.add(new PlacedProp(prop, marker.getInt("f", 0), marker.getInt("g", 0),
                key == null ? null : marker.getString(key, null), marker.getInt("turn", 0)));
        }
        return props;
    }
}
