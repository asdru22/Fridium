package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Everything a hero gets from what it wears, worked out at once: the stat modifiers and perks of each item
 * and of its enchantments, and the bonuses and perks of every armor set worn whole. An item and its enchantments give
 * what they do at the item's level, a set what it does at the lowest level among its pieces. Rebuilt whole whenever
 * equipment changes, so nothing has to be taken off piece by piece.
 *
 * @param stats one node holding every modifier; fresh each {@link #of}, so give it to one {@link StatNode} parent only
 * @param perks in the order of the items given, each item's own before those of its enchantments; then complete sets, in the order
 *              their first piece was given
 * @param strength what the worn weapon's level makes of its wearer's abilities; {@link Strength#NONE} without a weapon
 */
public record Loadout(StatNode stats, List<Perk> perks, Strength strength) {
    public Loadout {
        perks = List.copyOf(perks);
    }

    /**
     * What wearing {@code equipped} (no nulls) gives.
     */
    public static Loadout of(List<ItemInstance> equipped) {
        var stats = StatNode.empty();
        var perks = new ArrayList<Perk>();
        var strength = Strength.NONE;
        var pieces = new LinkedHashMap<ArmorSetDef, List<Integer>>();
        for (var item : equipped) {
            if (item.def().set() != null) pieces.computeIfAbsent(item.def().set(), set -> new ArrayList<>()).add(item.level());
            if (item.def().type().fits(EquipSlot.WEAPON)) strength = Strength.ofWeapon(item.level());
            var source = item.source();
            stats.addChild(item.stats());
            perks.addAll(item.def().perks(item.level()));
            for (var enchant : item.enchants()) {
                for (var bonus : enchant.def().bonuses(enchant.level(), item.level())) stats.addChild(bonus.build(source));
                perks.addAll(enchant.def().perks(enchant.level(), item.level()));
            }
        }
        pieces.forEach((set, levels) -> {
            if (levels.size() < ArmorSetDef.PIECES) return;
            var source = new Source.Set(set.id());
            for (var bonus : set.bonuses()) stats.addChild(bonus.build(source));
            perks.addAll(set.perks(Collections.min(levels)));
        });
        return new Loadout(stats, perks, strength);
    }
}
