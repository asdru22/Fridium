package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;

/**
 * The straight line a beam of light shines along, up to the first block in its way: plain geometry, apart from
 * {@link BeamSystem} so it is tested alone.
 */
record BeamPath(Vector3 from, Vector3 to) {
    /**
     * Tiles from the beam at which someone still stands in it, and how far their feet may be over or under it: as for
     * the bolts a Light Beam shoots.
     */
    static final float RADIUS = 0.35f, HEIGHT = 1.5f;
    /**
     * Tiles between the points looked at along the way.
     */
    private static final float STEP = 0.05f;

    /**
     * The beam from {@code from} along {@code dir}, a unit vector, that rises {@code slope} blocks each tile and reaches
     * {@code range} tiles over the floor, unless a block, a wall, the floor or the end of the map stops it.
     */
    static BeamPath of(Level level, Vector3 from, Vector2 dir, float slope, float range) {
        var free = new Vector3(from);
        int steps = Math.max(1, (int) Math.ceil(range / STEP));
        for (int i = 0; i <= steps; i++) {
            float along = range * i / steps;
            float f = from.x + dir.x * along, g = from.y + dir.y * along, h = from.z + slope * along;
            if (!level.inside(Ground.tile(f), Ground.tile(g)) || !Float.isNaN(level.blockTopAt(f, g, h))) break;
            free.set(f, g, h);
        }
        return new BeamPath(new Vector3(from), free);
    }

    /**
     * Whether someone with its feet at {@code feet} stands in it.
     */
    boolean touches(Vector3 feet) {
        return touches(feet, 0);
    }

    /**
     * {@link #touches(Vector3)} for a thing {@code radius} tiles wider to each side than someone.
     */
    boolean touches(Vector3 feet, float radius) {
        float df = to.x - from.x, dg = to.y - from.y, length2 = df * df + dg * dg;
        // How far along, from 0 to 1, it comes closest on the floor.
        float share = length2 == 0 ? 0 : Math.clamp(((feet.x - from.x) * df + (feet.y - from.y) * dg) / length2, 0f, 1f);
        return Vector2.dst(from.x + df * share, from.y + dg * share, feet.x, feet.y) <= RADIUS + radius
            && Math.abs(from.z + (to.z - from.z) * share - feet.z) <= HEIGHT;
    }
}
