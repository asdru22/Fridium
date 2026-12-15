package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;

import java.util.List;

/**
 * A helmet, chestplate and boots that give more when all worn together: data only, one constant per id in
 * {@link ArmorSets}. Items name their set ({@link ItemDef#set}); the set does not list its items.
 *
 * @param id          unique key in {@link ArmorSets}
 * @param name        shown in the tooltip
 * @param description what wearing all {@link #PIECES} gives, for the detailed tooltip
 * @param bonuses     stat modifiers its wearer gets while wearing all {@link #PIECES}
 * @param perks       perks its wearer gets while wearing all {@link #PIECES}
 */
public record ArmorSetDef(String id, String name, String description, List<Bonus> bonuses, List<Perk> perks) {
    /**
     * Different pieces of a set, one per armor slot; the bonus needs every one worn.
     */
    public static final int PIECES = 3;

    public ArmorSetDef {
        bonuses = List.copyOf(bonuses);
        perks = List.copyOf(perks);
        if (bonuses.isEmpty() && perks.isEmpty()) throw new IllegalArgumentException(id + ": gives nothing");
    }

    /**
     * A set whose bonus only changes stats. Registers itself in {@link ArmorSets}, so only call it for a constant
     * there.
     */
    static ArmorSetDef of(String id, String name, String description, Bonus... bonuses) {
        return ArmorSets.REGISTRY.register(new ArmorSetDef(id, name, description, List.of(bonuses), List.of()));
    }
}
