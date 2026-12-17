package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.level.SpawnPool;

import java.util.List;

/**
 * The spawn pools a generated room's fights pick from at each depth. Today every depth has the same orcs; plan step 10
 * moves this to content data, by depth.
 */
public final class DepthMobs {
    private static final List<SpawnPool> POOLS =
        List.of(new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1))));

    private DepthMobs() {
    }

    /**
     * The pools of {@code depth}, never empty, with distinct names.
     */
    public static List<SpawnPool> pools(int depth) {
        return POOLS;
    }
}
