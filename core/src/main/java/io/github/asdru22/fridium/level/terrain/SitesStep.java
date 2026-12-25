package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.Sites;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;

/**
 * Picks where heroes appear, by the middle of the map, and where the camps and chests are, all well apart.
 */
final class SitesStep {
    /**
     * King moves around where heroes appear, and around a site, that stay free of obstacles.
     */
    private static final int START_CLEAR = 2, SITE_CLEAR = 1;

    private SitesStep() {
    }

    /**
     * Where everything goes, each the middle of 3 by 3 tiles of land.
     */
    record Placed(int start, List<Integer> camps, List<Integer> chests) {
        /**
         * The camps, then the chests.
         */
        List<Integer> sites() {
            var all = new ArrayList<>(camps);
            all.addAll(chests);
            return all;
        }
    }

    /**
     * @throws IllegalStateException if the land has no 3 by 3 tiles for heroes to appear in
     */
    static Placed run(TerrainPlan plan, Sites sites, SplittableRandom rng) {
        int start = start(plan);
        plan.keepClear(start, START_CLEAR);
        var free = new ArrayList<Integer>();
        for (int i = 0; i < plan.size(); i++) if (plan.land[i] && plan.landAround(i, SITE_CLEAR)) free.add(i);
        Collections.shuffle(free, Random.from(rng));
        var taken = new ArrayList<>(List.of(start));
        var camps = new ArrayList<Integer>();
        var chests = new ArrayList<Integer>();
        for (int tile : free) {
            // In turns, so a map with too little room lacks some of both.
            boolean camp = camps.size() < sites.camps()
                && (chests.size() == sites.chests() || camps.size() * sites.chests() <= chests.size() * sites.camps());
            if (!camp && chests.size() == sites.chests()) break;
            if (taken.stream().anyMatch(other -> distance(plan, tile, other) < sites.spacing())) continue;
            taken.add(tile);
            (camp ? camps : chests).add(tile);
            plan.keepClear(tile, SITE_CLEAR);
        }
        return new Placed(start, camps, chests);
    }

    /**
     * The tile nearest the middle of the map with land all around.
     */
    private static int start(TerrainPlan plan) {
        int middle = plan.index(plan.width / 2, plan.height / 2), best = -1;
        for (int i = 0; i < plan.size(); i++)
            if (plan.land[i] && plan.landAround(i, 1)
                && (best < 0 || distance(plan, i, middle) < distance(plan, best, middle))) best = i;
        if (best < 0) throw new IllegalStateException("No land for heroes to appear on");
        return best;
    }

    private static double distance(TerrainPlan plan, int a, int b) {
        return Math.hypot(plan.f(a) - plan.f(b), plan.g(a) - plan.g(b));
    }
}
