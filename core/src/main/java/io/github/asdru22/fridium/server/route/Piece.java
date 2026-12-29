package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.NpcDef;


/**
 * One marker a {@link Content} puts in a room, wherever the room's builder finds a free tile for it.
 *
 * @param ref  what its marker names ({@link MarkerKind#ref}), or null for a kind naming nothing
 * @param pool the pool a mob marker names, which the builder adds to the level; null for other kinds
 * @param away whether it stands away from where heroes appear, as mobs do, so a fight never starts on top of them
 */
public record Piece(MarkerKind kind, String ref, SpawnPool pool, boolean away) {
    public Piece {
        if ((kind.ref == MarkerKind.Ref.POOL) != (pool != null))
            throw new IllegalArgumentException("A " + kind.id + " piece " + (pool == null ? "needs" : "takes no") + " pool");
        if (kind.ref == MarkerKind.Ref.EXIT)
            throw new IllegalArgumentException("A " + kind.id + " marker is not room content");
    }

    /**
     * A chest giving rolls of {@code table}, standing anywhere.
     */
    public static Piece chest(LootTable table) {
        return new Piece(MarkerKind.CHEST, LootTables.id(table), null, false);
    }

    /**
     * The NPC {@code npc}, standing anywhere.
     */
    public static Piece npc(NpcDef npc) {
        return new Piece(MarkerKind.NPC, npc.id(), null, false);
    }

    /**
     * An {@code enemy}, away from where heroes appear.
     */
    public static Piece mob(EnemyDef enemy) {
        var pool = SpawnPool.only(enemy);
        return new Piece(MarkerKind.MOB, pool.name(), pool, true);
    }
}
