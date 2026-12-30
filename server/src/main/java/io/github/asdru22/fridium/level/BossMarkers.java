package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Where a level's bosses start: the mob markers whose pool holds one. The chests and NPCs of the level are theirs and
 * stay away while one lives ({@link io.github.asdru22.fridium.components.inventory.ChestComponent#keepers},
 * {@link io.github.asdru22.fridium.components.npc.NpcComponent#keepers}).
 */
public final class BossMarkers {
    private BossMarkers() {
    }

    public static Set<Marker> of(Level level) {
        return level.markers(MarkerKind.MOB).stream()
            .filter(at -> level.pool(at.ref()).entries().stream().anyMatch(entry -> entry.enemy().boss()))
            .collect(Collectors.toUnmodifiableSet());
    }
}
