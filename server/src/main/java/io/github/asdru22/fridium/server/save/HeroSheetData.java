package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.SkillPick;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One hero's sheet as a save keeps it: ids only, like network messages, so a save outlives code changes that keep the
 * ids. Plain fields for the JSON reader. {@link #toStart} turns it back into a {@link HeroStart}.
 */
public final class HeroSheetData {
    public HeroClass hero;
    public int level, xp, coins;
    /**
     * Points left to spend, on top of what {@link #skills} cost.
     */
    public int skillPoints;
    /**
     * Ids of the unlocked skills, in unlock order.
     */
    public String[] skills = new String[0];
    /**
     * What it wears, each with its {@link SavedItem#slot}.
     */
    public SavedItem[] worn = new SavedItem[0];
    public SavedItem[] bag = new SavedItem[0];
    /**
     * Ids of the base stats changed for good, and what each is now, at the same index.
     */
    public String[] baseStats = new String[0];
    public double[] baseStatValues = new double[0];

    /**
     * What a new sheet made from this starts with. Values out of the rules' range are brought into it: level within
     * {@link LevelCurve#MAX_LEVEL}, XP short of the next level, coins and points not below 0, and no more points than
     * the level ever gave. Skills the hero could not unlock in its tree any more are dropped and their points given
     * back: a tree that changed is no reason to lose a game. So are changes to stats that are gone.
     *
     * @throws IllegalArgumentException for a missing hero class, or an id no item or enchantment has, or a worn item
     *                                  with no slot or in the same one as another
     */
    public HeroStart toStart() {
        if (hero == null) throw new IllegalArgumentException("Save names no hero class");
        int lv = Math.clamp(level, 0, LevelCurve.MAX_LEVEL);
        int toNext = lv >= LevelCurve.MAX_LEVEL ? 0 : LevelCurve.xpToNext(lv);
        int x = toNext == 0 ? 0 : Math.clamp(xp, 0, toNext - 1);
        var picked = keptSkills();
        int earned = LevelRewards.skillPoints(lv);
        int spent = picked.stream().mapToInt(SkillNode::cost).sum();
        int left = Math.max(0, earned - spent);
        // What a dropped skill cost is not known any more, so all points not spent on the kept ones are given back.
        int points = picked.size() < skills.length ? left : Math.clamp(skillPoints, 0, left);
        return new HeroStart(hero, lv, x, Math.max(0, coins), SkillPick.of(picked.toArray(SkillNode[]::new)), points,
            worn(), items(bag), changedStats());
    }

    private Map<Stat, Double> changedStats() {
        var changes = new EnumMap<Stat, Double>(Stat.class);
        for (int i = 0; i < Math.min(baseStats.length, baseStatValues.length); i++) {
            double value = baseStatValues[i];
            Stat.byId(baseStats[i]).ifPresent(stat -> changes.put(stat, value));
        }
        return changes;
    }

    /**
     * Those of {@link #skills} the hero's tree still has and lets it unlock after the ones kept before them, in unlock
     * order.
     */
    private List<SkillNode> keptSkills() {
        var tree = SkillTrees.of(hero);
        var kept = new ArrayList<SkillNode>();
        for (var id : skills)
            tree.get(id).filter(node -> !kept.contains(node) && tree.open(node, kept)).ifPresent(kept::add);
        return kept;
    }

    private Map<EquipSlot, ItemInstance> worn() {
        var items = new EnumMap<EquipSlot, ItemInstance>(EquipSlot.class);
        for (var d : worn) {
            if (d != null && (d.slot == null || items.put(d.slot, d.toItem()) != null))
                throw new IllegalArgumentException("Worn " + d.id + " has no slot of its own");
        }
        return items;
    }

    private static List<ItemInstance> items(SavedItem[] data) {
        var items = new ArrayList<ItemInstance>();
        for (var d : data) {
            if (d != null) items.add(d.toItem());
        }
        return items;
    }
}
