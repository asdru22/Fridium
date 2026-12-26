package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;

/**
 * Every armor set in the game. Sets name no items, so this class never touches the item groups: items refer to it,
 * not the reverse, and class initialization cannot loop.
 */
public final class ArmorSets {
    /**
     * Declared before the constants: each registers itself here as {@link ArmorSetDef#of} builds it.
     */
    static final Registry<String, ArmorSetDef> REGISTRY = new Registry<>("armor set", ArmorSetDef::id);

    /**
     * Iron helmet, chestplate and boots: extra defense worn together.
     */
    public static final ArmorSetDef IRON = ArmorSetDef.of("iron",
        Bonus.flat(Stat.DEFENSE, 5));

    /**
     * Chain coif, mail and boots: more health and mana regained worn together.
     */
    public static final ArmorSetDef CHAIN = ArmorSetDef.of("chain",
        Bonus.flat(Stat.MAX_HEALTH, 20),
        Bonus.flat(Stat.MANA_REGEN, 2));

    /**
     * Obsidian helm, plate and boots: more defense, and whoever hits the wearer is cut.
     */
    public static final ArmorSetDef OBSIDIAN = ArmorSetDef.of("obsidian",
        List.of(Bonus.flat(Stat.DEFENSE, 10)),
        List.of(new Thorns(5)));

    private ArmorSets() {
    }

    public static List<ArmorSetDef> all() {
        return REGISTRY.all();
    }
}
