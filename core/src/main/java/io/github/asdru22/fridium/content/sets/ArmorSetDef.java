package io.github.asdru22.fridium.content.sets;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;
import java.util.function.IntFunction;

/**
 * A helmet, chestplate and boots that give more when all worn together: data only, one constant per id in
 * {@link ArmorSets}. Items name their set ({@link ItemDef#set}); the set does not list its items.
 *
 * @param id          unique key in {@link ArmorSets}
 * @param hero        the class it is made for, which finds it more often; null for one that suits everyone. Every class
 *                    may wear it either way.
 * @param bonuses     stat modifiers its wearer gets while wearing all {@link #PIECES}
 * @param perksAt     what its wearer does about hits while wearing all {@link #PIECES}, for a set of a level from 1; its
 *                    {@link #perks}
 */
public record ArmorSetDef(String id, HeroClass hero, List<Bonus> bonuses, IntFunction<List<Perk>> perksAt) {
    /**
     * Different pieces of a set, one per armor slot; the bonus needs every one worn.
     */
    public static final int PIECES = 3;

    public ArmorSetDef {
        bonuses = List.copyOf(bonuses);
        if (bonuses.isEmpty() && perksAt.apply(1).isEmpty()) throw new IllegalArgumentException(id + ": gives nothing");
    }

    /**
     * Whether it is made for heroes of class {@code kind}, or for everyone.
     */
    public boolean suits(HeroClass kind) {
        return hero == null || hero == kind;
    }

    /**
     * The perks of a set of {@code level}, which is the lowest among the pieces worn. One that gives a fixed amount grows
     * it by itself, with {@link io.github.asdru22.fridium.content.progression.ItemGrowth}.
     */
    public List<Perk> perks(int level) {
        return perksAt.apply(level);
    }

    /**
     * What wearing all of it gives at {@code level}: the bundle's {@code set.<id>.description}, naming each stat it changes
     * by the stat's name in lower case ({@code {defense}}) and the numbers of its perks.
     */
    public Description description(int level) {
        var source = new Source.Set(id);
        var stats = StatNode.of(bonuses.stream().map(b -> b.build(source)).toArray(StatNode[]::new));
        return Description.of(Description.key("set", id), DescriptionArgs.of(stats).and(DescriptionArgs.all(perks(level))));
    }

    /**
     * A set for {@code hero} whose bonus is {@code perk}, the same at every level. Registers itself in {@link ArmorSets}, so
     * only call it for a constant there.
     */
    static ArmorSetDef of(String id, HeroClass hero, Perk perk) {
        return growing(id, hero, level -> perk);
    }

    /**
     * A set for {@code hero} whose bonus is the perk {@code perkAt} says one of a level has; registers itself like
     * {@link #of}.
     */
    static ArmorSetDef growing(String id, HeroClass hero, IntFunction<Perk> perkAt) {
        return ArmorSets.REGISTRY.register(new ArmorSetDef(id, hero, List.of(), level -> List.of(perkAt.apply(level))));
    }
}
