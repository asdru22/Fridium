package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.random.Weighted;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static io.github.asdru22.fridium.content.enemies.Enemies.ORC;
import static io.github.asdru22.fridium.content.enemies.Enemies.ORC_BRUTE;
import static io.github.asdru22.fridium.content.enemies.Enemies.ORC_LANCER;
import static io.github.asdru22.fridium.content.enemies.Enemies.ORC_SCOUT;

/**
 * Every group of mobs a generated fight may hold. Each kind of orc is first met beside plain ones, a kind per depth,
 * then mixed with the others; packs of plain orcs are half as likely as the rest. A new group is a new entry.
 */
public final class MobGroups {
    public static final List<MobGroup> ALL = List.of(
        MobGroup.from(1, 1, ORC, ORC),
        MobGroup.from(1, 1, ORC, ORC, ORC),
        MobGroup.from(2, 2, ORC_BRUTE, ORC),
        MobGroup.from(3, 2, ORC_LANCER, ORC_LANCER),
        MobGroup.from(3, 2, ORC_LANCER, ORC_LANCER, ORC),
        MobGroup.from(4, 2, ORC_SCOUT, ORC, ORC),
        MobGroup.from(5, 2, ORC_LANCER, ORC_LANCER, ORC_SCOUT),
        MobGroup.from(5, 2, ORC_BRUTE, ORC_LANCER, ORC_LANCER),
        MobGroup.from(5, 2, ORC_BRUTE, ORC_SCOUT));

    /**
     * What fills the places of a fight no group fits in any more: a single plain orc.
     */
    public static final MobGroup FILLER = MobGroup.from(1, 1, ORC);

    private MobGroups() {
    }

    /**
     * Groups that appear at {@code depth}, picked by weight, of {@code count} mobs in all.
     */
    public static List<MobGroup> fill(int depth, int count, SplittableRandom rng) {
        var groups = new ArrayList<MobGroup>();
        for (int left = count; left > 0; left -= groups.getLast().size()) {
            var fitting = fitting(depth, left);
            groups.add(fitting.isEmpty() ? FILLER : new Weighted<>(fitting, MobGroup::weight).pick(rng));
        }
        return groups;
    }

    /**
     * The groups of at most {@code most} mobs that appear at {@code depth}; empty if none is that small.
     */
    public static List<MobGroup> fitting(int depth, int most) {
        return ALL.stream().filter(group -> group.fromDepth() <= depth && group.size() <= most).toList();
    }
}
