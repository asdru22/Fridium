package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * The last keg of a chain of at least {@code from} reaches {@code further} times as far, and deals the share {@code more}
 * on top (0.2 for 20%) for each keg before it, up to {@code most} of them.
 */
public record BigBang(int from, float further, double more, int most) implements KegUpgrade {
    private boolean meant(KegBlast blast) {
        return blast.last() && blast.before() + 1 >= from;
    }

    @Override
    public ReachShape reaching(KegBlast blast, ReachShape reach) {
        return meant(blast) ? reach.scaled(further) : reach;
    }

    @Override
    public Hit striking(KegBlast blast, Hit hit) {
        return meant(blast) ? hit.scaled(1 + more * Math.min(most, blast.before())) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("from", (double) from, "further", (double) further, "more", more * 100, "most", (double) most);
    }
}
