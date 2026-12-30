package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.ecs.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Server side, on a burning campfire: whose hero it healed already. Kept in the room's state too, so it heals each hero
 * once for the whole game.
 */
public final class CampfireComponent implements Component {
    /**
     * Ids of the players, not their connections: one who comes back finds it as it left it.
     */
    public final Set<String> usedBy = new HashSet<>();
}
