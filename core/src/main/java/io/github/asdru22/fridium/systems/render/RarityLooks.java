package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.items.Rarity;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: how each {@link Rarity} looks, so content holds no colours. The name's colour, and the light beam over
 * an item on the floor, which grows taller with rarity.
 */
public final class RarityLooks {
    private record Look(Color color, float beamHeight) {
    }

    private static final Map<Rarity, Look> LOOKS = new EnumMap<>(Rarity.class);

    static {
        LOOKS.put(Rarity.COMMON, new Look(new Color(1f, 1f, 1f, 1f), 36));
        LOOKS.put(Rarity.RARE, new Look(new Color(0.3f, 0.55f, 1f, 1f), 48));
        LOOKS.put(Rarity.EPIC, new Look(new Color(0.95f, 0.2f, 0.2f, 1f), 63));
        LOOKS.put(Rarity.LEGENDARY, new Look(new Color(1f, 0.6f, 0.1f, 1f), 81));
        LOOKS.put(Rarity.MYTHIC, new Look(new Color(0.2f, 0.95f, 0.95f, 1f), 102));
    }

    private RarityLooks() {
    }

    /**
     * The colour of {@code rarity}'s name and beam; white for null.
     */
    public static Color color(Rarity rarity) {
        return rarity == null ? Color.WHITE : LOOKS.get(rarity).color();
    }

    /**
     * How tall {@code rarity}'s light beam is, in game pixels.
     */
    public static float beamHeight(Rarity rarity) {
        return LOOKS.get(rarity).beamHeight();
    }
}
