package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.HeroStart;
import io.github.asdru22.fridium.server.SkillPick;

import java.util.ArrayList;
import java.util.List;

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
     * Ids of the unlocked skills.
     */
    public String[] skills = new String[0];
    public Protocol.ItemData[] worn = new Protocol.ItemData[0];
    public Protocol.ItemData[] bag = new Protocol.ItemData[0];

    /**
     * What a new sheet made from this starts with. Values out of the rules' range are brought into it: level within
     * {@link LevelCurve#MAX_LEVEL}, XP short of the next level, coins and points not below 0, and no more points than
     * the level ever gave.
     *
     * @throws IllegalArgumentException for a missing hero class, or an id no skill, item or enchantment has
     */
    public HeroStart toStart() {
        if (hero == null) throw new IllegalArgumentException("Save names no hero class");
        int lv = Math.clamp(level, 0, LevelCurve.MAX_LEVEL);
        int toNext = lv >= LevelCurve.MAX_LEVEL ? 0 : LevelCurve.xpToNext(lv);
        int x = toNext == 0 ? 0 : Math.clamp(xp, 0, toNext - 1);
        var tree = SkillTrees.of(hero);
        var picked = new ArrayList<SkillNode>();
        for (var id : skills) {
            var node = tree.get(id);
            if (node == null) throw new IllegalArgumentException(hero + " has no skill " + id);
            picked.add(node);
        }
        int earned = LevelRewards.skillPoints(lv);
        int spent = picked.stream().mapToInt(SkillNode::cost).sum();
        int points = Math.clamp(skillPoints, 0, Math.max(0, earned - spent));
        return new HeroStart(hero, lv, x, Math.max(0, coins), SkillPick.of(picked.toArray(SkillNode[]::new)), points,
            items(worn), items(bag));
    }

    private static List<ItemInstance> items(Protocol.ItemData[] data) {
        var items = new ArrayList<ItemInstance>();
        for (var d : data) {
            if (d != null) items.add(ItemInstance.of(d));
        }
        return items;
    }
}
