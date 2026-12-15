package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Everything a hero gets from what it wears, worked out at once: the stat modifiers of each item and of its
 * enchantments, the perks of those enchantments, and the bonuses and perks of every armor set worn whole. Rebuilt whole whenever equipment changes, so nothing has to be
 * taken off piece by piece.
 *
 * @param stats one node holding every modifier; fresh each {@link #of}, so give it to one {@link StatNode} parent only
 * @param perks in the order of the items given, then of each item's enchantments; then complete sets, in the order
 *              their first piece was given
 */
public record Loadout(StatNode stats, List<Perk> perks) {
    public Loadout {
        perks = List.copyOf(perks);
    }

    /**
     * What wearing {@code equipped} (no nulls) gives.
     */
    public static Loadout of(List<ItemInstance> equipped) {
        var stats = StatNode.empty();
        var perks = new ArrayList<Perk>();
        var pieces = new LinkedHashMap<ArmorSetDef, Integer>();
        for (var item : equipped) {
            if (item.def().set() != null) pieces.merge(item.def().set(), 1, Integer::sum);
            var source = item.source();
            stats.addChild(item.stats());
            for (var enchant : item.enchants()) {
                for (var bonus : enchant.def().bonuses(enchant.level())) stats.addChild(bonus.build(source));
                perks.addAll(enchant.def().perks(enchant.level()));
            }
        }
        pieces.forEach((set, worn) -> {
            if (worn < ArmorSetDef.PIECES) return;
            var source = new Source.Set(set.id());
            for (var bonus : set.bonuses()) stats.addChild(bonus.build(source));
            perks.addAll(set.perks());
        });
        return new Loadout(stats, perks);
    }
}
