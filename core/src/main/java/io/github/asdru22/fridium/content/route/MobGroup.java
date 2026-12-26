package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;

import java.util.List;

/**
 * Mobs designed to be met together, which start next to each other. A fight is made of one or more groups.
 *
 * @param fromDepth the first depth it appears at, from 1; it keeps appearing deeper
 * @param weight    relative chance among the groups a fight may pick, at least 1
 * @param mobs      its members, one entry each
 */
public record MobGroup(int fromDepth, int weight, List<EnemyDef> mobs) {
    public MobGroup {
        mobs = List.copyOf(mobs);
        if (fromDepth < 1) throw new IllegalArgumentException("depth from " + fromDepth);
        if (weight < 1) throw new IllegalArgumentException("weight " + weight + " below 1");
        if (mobs.isEmpty()) throw new IllegalArgumentException("a group needs a mob");
    }

    static MobGroup from(int depth, int weight, EnemyDef... mobs) {
        return new MobGroup(depth, weight, List.of(mobs));
    }

    public int size() {
        return mobs.size();
    }
}
