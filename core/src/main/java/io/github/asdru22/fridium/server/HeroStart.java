package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * What a new {@link HeroSheet} starts with: its level, skills and items. Each preset builds its own, so a new hero
 * class needs no edits here: items go by {@link io.github.asdru22.fridium.content.heroes.HeroDef#canUse}, skills by the class's tree.
 */
public enum HeroStart {
    /**
     * A real game's start: level 0, no skill points, and only the first weapon the hero may use (in registration
     * order), worn, with no armor and an empty bag.
     */
    BASIC {
        @Override
        public int level() {
            return 0;
        }

        @Override
        public SkillsComponent skills(HeroClass kind) {
            return new SkillsComponent(SkillTrees.of(kind), 0);
        }

        @Override
        public InventoryComponent inventory(HeroClass kind) {
            var inventory = new InventoryComponent(kind);
            int slot = InventoryComponent.slotCell(EquipSlot.WEAPON);
            for (var def : Items.all()) {
                var item = ItemInstance.plain(def);
                if (def.type().slot != EquipSlot.WEAPON || !inventory.fits(slot, item)) continue;
                wear(inventory, item, slot);
                break;
            }
            return inventory;
        }
    },
    /**
     * For testing: the level cap, so all gear can be worn; every skill unlocked with {@link SkillTrees#START_POINTS}
     * points left over; every item, plain, the first one the hero may use for each slot worn (in registration order)
     * and the rest in the bag.
     */
    MAXED {
        @Override
        public int level() {
            return LevelCurve.MAX_LEVEL;
        }

        /**
         * Buys every skill the usual way, with points for all of them on top of the leftover ones. The tree lists each
         * skill's requirements before it, so tree order buys nothing before what it requires. The stats and abilities
         * bought into are thrown away: each body gets the skills' effects through {@link SkillsComponent#apply}.
         */
        @Override
        public SkillsComponent skills(HeroClass kind) {
            var tree = SkillTrees.of(kind);
            int cost = tree.nodes().stream().mapToInt(SkillNode::cost).sum();
            var skills = new SkillsComponent(tree, cost + SkillTrees.START_POINTS);
            var stats = new StatsComponent();
            var abilities = new AbilitiesComponent();
            for (var node : tree.nodes())
                if (!skills.unlock(node, stats, abilities))
                    throw new IllegalStateException(kind + "'s tree lists " + node.id() + " before what it requires");
            return skills;
        }

        @Override
        public InventoryComponent inventory(HeroClass kind) {
            var inventory = new InventoryComponent(kind);
            for (var def : Items.all()) {
                var item = ItemInstance.plain(def);
                int slot = InventoryComponent.slotCell(def.type().slot);
                if (inventory.get(slot) == null && inventory.fits(slot, item)) wear(inventory, item, slot);
                else if (!inventory.store(item)) throw new IllegalStateException(kind + "'s starting bag is too full");
            }
            return inventory;
        }
    };

    /**
     * The level a new hero starts at.
     */
    public abstract int level();

    /**
     * A new hero's skills and points, with nothing applied to any body yet.
     */
    public abstract SkillsComponent skills(HeroClass kind);

    /**
     * A new hero's items.
     */
    public abstract InventoryComponent inventory(HeroClass kind);

    /**
     * Puts {@code item} in slot cell {@code slot} through the bag, the inventory's one way in.
     */
    private static void wear(InventoryComponent inventory, ItemInstance item, int slot) {
        int free = inventory.firstFree();
        if (!inventory.store(item) || !inventory.move(free, slot))
            throw new IllegalStateException("Cannot wear " + item.def().id() + " in cell " + slot);
    }
}
