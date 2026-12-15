package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Stat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every armor set in the game. Sets name no items, so this class never touches the item groups: items refer to it,
 * not the reverse, and class initialization cannot loop.
 */
public final class ArmorSets {
    /**
     * Declared before the constants: each registers itself here as it is built.
     */
    private static final Map<String, ArmorSetDef> BY_ID = new LinkedHashMap<>();

    /**
     * Iron helmet, chestplate and boots: extra defense worn together.
     */
    public static final ArmorSetDef IRON = register(ArmorSetDef.of("iron", "Iron", Bonus.flat(Stat.DEFENSE, 5)));

    private ArmorSets() {
    }

    private static ArmorSetDef register(ArmorSetDef set) {
        if (BY_ID.put(set.id(), set) != null) throw new IllegalStateException("Duplicate set id " + set.id());
        return set;
    }

    public static List<ArmorSetDef> all() {
        return List.copyOf(BY_ID.values());
    }
}
