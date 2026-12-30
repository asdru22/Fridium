package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;

import java.util.Map;

/**
 * A keg its hero sets off from at least {@code distance} tiles away deals the share {@code more} more damage (0.4 for
 * 40%). Those a foe or another keg sets off get nothing.
 */
public record LongShot(float distance, double more) implements KegUpgrade {
    @Override
    public Hit striking(KegBlast blast, Hit hit) {
        return blast.shot() >= distance ? hit.scaled(1 + more) : hit;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("distance", (double) distance, "more", more * 100);
    }
}
