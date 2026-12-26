package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.route.MobGroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Sets up a camp: mobs of one or more groups on a few tiles, those of a group right beside each other, as some fight
 * only side by side.
 */
public final class Camp {
    /**
     * Tiles between two mobs of a group, at most, while there is room: as far as a lancer's spear wall reaches.
     */
    private static final double BESIDE = 2;

    private Camp() {
    }

    /**
     * A mob and where it starts.
     */
    public record Mob(EnemyDef enemy, Spot at) {
    }

    /**
     * The mobs of {@code groups} on {@code free} tiles, at least one per mob. The largest group picks first.
     */
    public static List<Mob> set(List<MobGroup> groups, List<Spot> free, SplittableRandom rng) {
        var left = new ArrayList<>(free);
        var mobs = new ArrayList<Mob>();
        for (var group : groups.stream().sorted(Comparator.comparingInt(MobGroup::size).reversed()).toList()) {
            var roomy = left.stream()
                .filter(a -> left.stream().filter(b -> a.distance(b) <= BESIDE).count() >= group.size()).toList();
            var from = roomy.isEmpty() ? left : roomy;
            var first = from.get(rng.nextInt(from.size()));
            for (var enemy : group.mobs()) {
                double nearest = left.stream().mapToDouble(first::distance).min().orElseThrow();
                var spots = left.stream().filter(s -> first.distance(s) == nearest).toList();
                var at = spots.get(rng.nextInt(spots.size()));
                left.remove(at);
                mobs.add(new Mob(enemy, at));
            }
        }
        return mobs;
    }
}
