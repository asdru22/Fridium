package io.github.asdru22.fridium.server.start;

import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.Progress;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;
import java.util.Map;

/**
 * What one new {@link io.github.asdru22.fridium.server.HeroSheet} starts with, bound to one hero class. {@link #basic}
 * is a real game's start; a {@link HeroPreset} makes others.
 *
 * @param hero        the class it is for
 * @param level       starting level
 * @param xp          XP already gained towards the next level
 * @param coins       coins already owned
 * @param skills      skills already unlocked
 * @param skillPoints points left to spend, on top of what {@code skills} cost
 * @param worn        items worn, by the slot each is in
 * @param bag         items in the bag, filled from the first cell
 * @param baseStats   base stats that are not those of its class, and what each is
 */
public record HeroStart(HeroClass hero, int level, int xp, int coins, SkillPick skills, int skillPoints,
                        Map<EquipSlot, ItemInstance> worn, List<ItemInstance> bag, Map<Stat, Double> baseStats) {
    public HeroStart {
        worn = Map.copyOf(worn);
        bag = List.copyOf(bag);
        baseStats = Map.copyOf(baseStats);
    }

    /**
     * A start with the base stats of its class.
     */
    public HeroStart(HeroClass hero, int level, int xp, int coins, SkillPick skills, int skillPoints,
                     Map<EquipSlot, ItemInstance> worn, List<ItemInstance> bag) {
        this(hero, level, xp, coins, skills, skillPoints, worn, bag, Map.of());
    }

    /**
     * Level 0, no XP, coins or skill points, and only the {@link #basicWeapon} worn, with an empty bag.
     */
    public static HeroStart basic(HeroClass hero) {
        return new HeroStart(hero, 0, 0, 0, SkillPick.NONE, 0, Map.of(EquipSlot.WEAPON, basicWeapon(hero)),
            List.of());
    }

    /**
     * {@code hero}'s {@link io.github.asdru22.fridium.content.heroes.HeroDef#starterWeapon}, plain, of level 1.
     */
    public static ItemInstance basicWeapon(HeroClass hero) {
        return ItemInstance.plain(Heroes.of(hero).starterWeapon());
    }

    /**
     * The starting level, XP and coins.
     *
     * @throws IllegalArgumentException for values no hero can have
     */
    public Progress newProgress() {
        return new Progress(level, xp, coins);
    }

    /**
     * The starting base stats.
     */
    public HeroBaseStats newBaseStats() {
        var stats = new HeroBaseStats(Heroes.of(hero));
        stats.replaceChanges(baseStats);
        return stats;
    }

    /**
     * The starting skills and points, with nothing applied to any body yet. The skills are unlocked in the order they
     * were picked, which for a saved hero is the order it unlocked them in: another could meet a gate too early.
     *
     * @throws IllegalArgumentException for a skill outside the class's tree, or one picked before what it requires
     */
    public SkillsComponent newSkills() {
        var tree = SkillTrees.of(hero);
        return SkillsComponent.owning(tree, skills.from(tree), skillPoints);
    }

    /**
     * The starting items.
     *
     * @throws IllegalArgumentException for a worn item the class cannot use or that does not go in its slot, or a bag that
     *                                  overflows
     */
    public InventoryComponent newInventory() {
        var inventory = new InventoryComponent(hero);
        worn.forEach((slot, item) -> {
            int free = inventory.firstFree();
            // Through the bag, the inventory's one way in.
            if (!inventory.store(item) || !inventory.move(free, InventoryComponent.slotCell(slot)))
                throw new IllegalArgumentException(hero + " cannot wear " + item.def().id() + " as " + slot);
        });
        for (var item : bag)
            if (!inventory.store(item)) throw new IllegalArgumentException(hero + "'s starting bag is too full");
        return inventory;
    }
}
