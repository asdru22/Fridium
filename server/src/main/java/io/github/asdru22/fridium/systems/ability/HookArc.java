package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.Optional;

/**
 * The jump that takes a hero onto the block its grappling hook holds, coming down just inside the edge of its top. One
 * close to the block goes up along its side first, held back by it.
 *
 * @param dir   unit vector it goes along, on the f and g axes
 * @param speed tiles per second along the floor
 * @param lift  tiles per second it leaves the ground at, under the gravity of actors
 * @param ticks ticks until it is down again
 */
record HookArc(Vector2 dir, float speed, float lift, int ticks) {
    /**
     * Blocks it flies over the top of the block, at most.
     */
    private static final float OVER = 0.4f;
    /**
     * Tiles kept free between a hero that landed and the edges of the block.
     */
    private static final float INSIDE = 0.05f;

    /**
     * The jump of a hero of {@code body} at {@code pos}, whose hook holds the side of {@code tile} at {@code held}, onto a top at most
     * {@code climb} blocks higher than the ground below the hero. Empty for a higher block, one without room for the hero
     * on it, as under a barrier, and one the hero is under, as a tree's leaves.
     */
    static Optional<HookArc> of(Ground level, Hitbox body, Vector3 pos, Vector3 held, GridPoint2 tile, float climb) {
        float ground = Collision.ground(level, body, pos.x, pos.y, pos.z);
        float f = inside(body, held.x, tile.x), g = inside(body, held.y, tile.y);
        float top = level.floor(tile.x, tile.y, f, g, body.radius(), ground + climb + Collision.EPSILON);
        // Not NaN either, for a tile with no top that low.
        if (!(top > ground + Collision.STEP_UP)) return Optional.empty();
        if (!Collision.fits(level, body, f, g, top, 0)
            || Collision.headroom(level, body, pos.x, pos.y, pos.z) < top + body.height()) return Optional.empty();

        float rise = Math.max(0, top - pos.z);
        float lift = (float) Math.sqrt(2 * GravityComponent.ACTOR * (rise + OVER));
        // Counted as physics moves it: ticks until it is as high as the top, and until it is below it again.
        int up = 0, ticks = 0;
        for (float h = 0, v = lift; v > 0 || h >= rise; ticks++) {
            if (h < rise) up++;
            v -= GravityComponent.ACTOR * Network.TICK;
            h += v * Network.TICK;
        }
        var way = new Vector2(f - pos.x, g - pos.y);
        float length = way.len();
        way.nor();
        float before = Math.clamp(HookSystem.distance(body, pos, way, tile, 0.5f), 0, length);
        // Fast enough for the whole way in all its time, and for what is over the block in the time it is up there.
        float speed = Math.max(length / ticks, (length - before) / (ticks - up)) / Network.TICK;
        return Optional.of(new HookArc(way, speed, lift, ticks));
    }

    /**
     * Where {@code body}, which came to {@code tile} at {@code at}, on one axis, fits on it: as near as it can.
     */
    private static float inside(Hitbox body, float at, int tile) {
        float room = 0.5f - body.radius() - INSIDE;
        return Math.clamp(at, tile - room, tile + room);
    }
}
