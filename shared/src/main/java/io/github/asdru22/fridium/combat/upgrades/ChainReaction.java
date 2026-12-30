package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;

import java.util.Map;

/**
 * Kegs of {@code more} further casts can stand, and a blast sets off the hero's other kegs in its reach, each of which
 * hurts by the share {@code harder} more than the one before: 0.25 for 25%, 50%, 75% and so on.
 */
public record ChainReaction(int more, double harder) implements KegUpgrade {
    @Override
    public int sets() {
        return more;
    }

    @Override
    public boolean chains() {
        return true;
    }

    @Override
    public Hit striking(KegBlast blast, Hit hit) {
        return hit.scaled(1 + harder * blast.before());
    }

    /**
     * How many casts can stand in all, and how much {@code harder} each keg hurts, in percent.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("sets", 1.0 + more, "harder", harder * 100);
    }
}
