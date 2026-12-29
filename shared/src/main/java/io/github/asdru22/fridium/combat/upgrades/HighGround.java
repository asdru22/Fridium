package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;

import java.util.Map;

/**
 * The hook pulls its hero up onto the block it holds, if that is at most {@code blocks} higher than where it stands.
 */
public record HighGround(float blocks) implements HookUpgrade {
    @Override
    public float climb() {
        return blocks;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("blocks", (double) blocks);
    }
}
