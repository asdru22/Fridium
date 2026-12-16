package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.progression.Progress;

import java.util.HashSet;
import java.util.List;

/**
 * What one new {@link HeroSheet} starts with, bound to one hero class. {@link #basic} is a real game's start;
 * a {@link HeroPreset} makes others.
 *
 * @param hero        the class it is for
 * @param level       starting level
 * @param xp          XP already gained towards the next level
 * @param coins       coins already owned
 * @param skills      skills already unlocked
 * @param skillPoints points left to spend, on top of what {@code skills} cost
 * @param worn        items worn, each in the first slot of its type still empty
 * @param bag         items in the bag, filled from the first cell
 */
public record HeroStart(HeroClass hero, int level, int xp, int coins, SkillPick skills, int skillPoints,
                        List<ItemInstance> worn, List<ItemInstance> bag) {
    public HeroStart {
        worn = List.copyOf(worn);
        bag = List.copyOf(bag);
    }

    /**
     * Level 0, no XP, coins or skill points, and only the {@link #basicWeapon} worn, with an empty bag.
     */
    public static HeroStart basic(HeroClass hero) {
        return new HeroStart(hero, 0, 0, 0, SkillPick.NONE, 0, List.of(basicWeapon(hero)), List.of());
    }

    /**
     * The first weapon {@code hero} may use, in {@link Items#all} order, plain.
     */
    static ItemInstance basicWeapon(HeroClass hero) {
        var inventory = new InventoryComponent(hero);
        int slot = InventoryComponent.slotCell(EquipSlot.WEAPON);
        return Items.all().stream()
            .filter(def -> def.type().fits(EquipSlot.WEAPON))
            .map(ItemInstance::plain)
            .filter(item -> inventory.fits(slot, item))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No weapon for " + hero));
    }

    /**
     * The starting level, XP and coins.
     *
     * @throws IllegalArgumentException for values no hero can have
     */
    Progress newProgress() {
        return new Progress(level, xp, coins);
    }

    /**
     * The starting skills and points, with nothing applied to any body yet.
     *
     * @throws IllegalArgumentException for a skill outside the class's tree, or one picked without what it requires
     */
    public SkillsComponent newSkills() {
        var tree = SkillTrees.of(hero);
        var picked = new HashSet<>(skills.from(tree));
        for (var node : picked)
            if (tree.get(node.id()) != node)
                throw new IllegalArgumentException(hero + "'s tree has no skill " + node.id());
        var result = new SkillsComponent(tree, picked.stream().mapToInt(SkillNode::cost).sum() + skillPoints);
        // Bought the usual way. The tree lists each skill's requirements before it, so tree order buys nothing before
        // what it requires. The stats and abilities bought into are thrown away: each body gets the skills' effects
        // through SkillsComponent#apply.
        var stats = new StatsComponent();
        var abilities = new AbilitiesComponent();
        for (var node : tree.nodes())
            if (picked.contains(node) && !result.unlock(node, stats, abilities))
                throw new IllegalArgumentException(hero + " cannot have " + node.id() + " without what it requires");
        return result;
    }

    /**
     * The starting items.
     *
     * @throws IllegalArgumentException for a worn item the class cannot use or whose slots are all taken, or a bag that
     *                                  overflows
     */
    public InventoryComponent newInventory() {
        var inventory = new InventoryComponent(hero);
        for (var item : worn) {
            int free = inventory.firstFree();
            // Through the bag, the inventory's one way in; into the first of its slots still empty.
            int slot = item.def().type().slots.stream().mapToInt(InventoryComponent::slotCell)
                .filter(cell -> inventory.get(cell) == null).findFirst().orElse(-1);
            if (slot < 0 || !inventory.store(item) || !inventory.move(free, slot))
                throw new IllegalArgumentException(hero + " cannot wear " + item.def().id());
        }
        for (var item : bag)
            if (!inventory.store(item)) throw new IllegalArgumentException(hero + "'s starting bag is too full");
        return inventory;
    }
}
