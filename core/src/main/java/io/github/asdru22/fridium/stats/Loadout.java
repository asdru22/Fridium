package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything a hero gets from what it wears, worked out at once: the stat modifiers of each item and of its
 * enchantments, and the perks of those enchantments. Rebuilt whole whenever equipment changes, so nothing has to be
 * taken off piece by piece.
 *
 * @param stats one node holding every modifier; fresh each {@link #of}, so give it to one {@link StatNode} parent only
 * @param perks in the order of the items given, then of each item's enchantments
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
        for (var item : equipped) {
            var source = item.source();
            stats.addChild(item.stats());
            for (var enchant : item.enchants()) {
                for (var bonus : enchant.def().bonuses(enchant.level())) stats.addChild(bonus.build(source));
                perks.addAll(enchant.def().perks(enchant.level()));
            }
        }
        return new Loadout(stats, perks);
    }
}
