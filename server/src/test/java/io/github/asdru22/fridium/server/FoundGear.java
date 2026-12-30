package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.loot.Finder;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.loot.LootPool;
import io.github.asdru22.fridium.content.loot.RarityOdds;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.SplittableRandom;

/**
 * For tests: what a lone hero wears as it meets the first boss, at depth 4 to 6. Worked out by playing the real loot
 * rules for 480 runs a depth: what it wears was found 1.5 levels before on average, and it has 415 to 766 coins by then.
 * The blacksmith in the campfire room right before the boss would raise a weapon and three pieces of armor to the boss's
 * depth for about 294 to 455 of them, which only a hero who saved up can pay. So here the weapon alone is raised, for
 * about a quarter of that, and each piece of armor stays 1 or 2 levels behind. The weapon is still a common one in 51 to
 * 58% of runs, about as {@link RarityOdds#ORDINARY} rolls one, and 30 to 69% have a whole set of their class, the more
 * the deeper: half of the time here. Artefacts (3 found by then), enchantments and skills are left out.
 */
final class FoundGear {
    private FoundGear() {
    }

    /**
     * A weapon of level {@code depth} and three pieces of armor for {@code hero}, each 1 or 2 levels below it.
     */
    static List<ItemInstance> of(HeroClass hero, int depth, SplittableRandom rng) {
        var def = Heroes.of(hero);
        // What the first zone gives: nothing legendary.
        var place = new LootPlace(depth, Rarity.EPIC);
        var gear = new ArrayList<ItemDef>();
        gear.add(pick(LootPool.WEAPONS.items().stream().filter(item -> def.canUse(item.type())).toList(), place, rng));
        var armor = LootPool.ARMOR.items();
        if (rng.nextBoolean()) {
            var set = pick(armor.stream().filter(item -> item.suits(def)).toList(), place, rng).set();
            armor.stream().filter(item -> item.set() == set).forEach(gear::add);
        } else for (var slot : List.of(EquipSlot.HELMET, EquipSlot.CHESTPLATE, EquipSlot.BOOTS)) {
            var finder = new Finder(def, 0, place);
            ItemDef piece;
            do piece = LootPool.ARMOR.roll(RarityOdds.ORDINARY, finder, rng).orElseThrow();
            while (!piece.type().fits(slot));
            gear.add(piece);
        }
        // The weapon is first, the only one raised.
        return gear.stream().map(item -> ItemInstance.plain(item, item == gear.getFirst() ? depth : depth - 1 - rng.nextInt(2)))
            .toList();
    }

    private static ItemDef pick(Collection<ItemDef> items, LootPlace place, SplittableRandom rng) {
        return RarityOdds.ORDINARY.pick(items, place, 0, rng).orElseThrow();
    }
}
