package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * A start that suits any hero class, so one preset serves every hero and a new class needs no preset edits. Named ones
 * are in {@code launch/Presets}.
 *
 * @param skillPoints points to spend, on top of what {@code skills} cost unless the pick
 *                    {@link SkillPick#pointsLeft pays out of them}
 * @param wear items to put on. Each goes in its slot if the class can use it, else it is left out; one whose slot an
 *             earlier item took goes in the bag
 * @param bag  items for the bag, whatever the class
 */
public record HeroPreset(int level, int xp, int coins, SkillPick skills, int skillPoints, List<ItemInstance> wear,
                         List<ItemInstance> bag) {
    public HeroPreset {
        wear = List.copyOf(wear);
        bag = List.copyOf(bag);
    }

    /**
     * This preset for a hero of class {@code hero}. With no weapon it can use, it wears {@link HeroStart#basicWeapon}.
     */
    public HeroStart startFor(HeroClass hero) {
        var def = Heroes.of(hero);
        var worn = new EnumMap<EquipSlot, ItemInstance>(EquipSlot.class);
        var spare = new ArrayList<>(bag);
        for (var item : wear) {
            if (!def.canUse(item.def().type())) continue;
            var slot = item.def().type().slots.stream().filter(s -> !worn.containsKey(s)).findFirst();
            if (slot.isPresent()) worn.put(slot.get(), item);
            else spare.add(item);
        }
        worn.computeIfAbsent(EquipSlot.WEAPON, s -> HeroStart.basicWeapon(hero));
        int left = skills.pointsLeft(SkillTrees.of(hero), skillPoints);
        return new HeroStart(hero, level, xp, coins, skills, left, worn, spare);
    }
}
