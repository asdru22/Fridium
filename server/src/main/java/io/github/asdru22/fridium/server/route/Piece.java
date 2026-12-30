package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.props.PropDef;

/**
 * One marker or prop a {@link Content} puts in a room, wherever the room's builder finds a free tile for it.
 *
 * @param thing what it puts there, on tile (0, 0) until it is {@link Placed#moved}
 * @param pool  the pool a mob marker names, which the builder adds to the level; null for all else
 * @param away  whether it stands away from where heroes appear, as mobs do, so a fight never starts on top of them
 */
public record Piece(Placed thing, SpawnPool pool, boolean away) {
    public Piece {
        if ((thing.what() == Ref.POOL) != (pool != null))
            throw new IllegalArgumentException("A " + thing.id() + " piece " + (pool == null ? "needs" : "takes no") + " pool");
        if (thing.what() == Ref.EXIT) throw new IllegalArgumentException("A " + thing.id() + " is not room content");
    }

    /**
     * A {@code prop} naming {@code ref}, null for nothing, standing anywhere.
     */
    public static Piece prop(PropDef prop, String ref) {
        return new Piece(new PlacedProp(prop, 0, 0, ref), null, false);
    }

    /**
     * An {@code enemy}, away from where heroes appear.
     */
    public static Piece mob(EnemyDef enemy) {
        var pool = SpawnPool.only(enemy);
        return new Piece(new Marker(MarkerKind.MOB, 0, 0, pool.name()), pool, true);
    }
}
