package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;

/**
 * A helmet, chestplate and boots that give more when all worn together: data only, one constant per id in
 * {@link ArmorSets}. Items name their set ({@link ItemDef#set}); the set does not list its items.
 *
 * @param id          unique key in {@link ArmorSets}
 * @param bonuses     stat modifiers its wearer gets while wearing all {@link #PIECES}
 * @param perks       perks its wearer gets while wearing all {@link #PIECES}
 */
public record ArmorSetDef(String id, List<Bonus> bonuses, List<Perk> perks) {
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
     * What wearing all of it gives: the bundle's {@code set.<id>.description}, naming each stat it changes by the
     * stat's name in lower case ({@code {defense}}) and the numbers of its perks.
     */
    public Description description() {
        var source = new Source.Set(id);
        var stats = StatNode.of(bonuses.stream().map(b -> b.build(source)).toArray(StatNode[]::new));
        return Description.of(Description.key("set", id), DescriptionArgs.of(stats).and(DescriptionArgs.all(perks)));
    }

    /**
     * A set whose bonus only changes stats. Registers itself in {@link ArmorSets}, so only call it for a constant
     * there.
     */
    static ArmorSetDef of(String id, Bonus... bonuses) {
        return of(id, List.of(bonuses), List.of());
    }

    /**
     * A set that also gives perks; registers itself like {@link #of(String, Bonus...)}.
     */
    static ArmorSetDef of(String id, List<Bonus> bonuses, List<Perk> perks) {
        return ArmorSets.REGISTRY.register(new ArmorSetDef(id, bonuses, perks));
    }
}
