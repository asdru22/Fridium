package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * The straight line a beam of light shines along, up to the first block in its way: plain geometry, apart from
 * {@link BeamSystem} so it is tested alone.
 *
 * @param to   the last point it shines at
 * @param into just inside of the block that stops it; null if none does
 */
record BeamPath(Vector3 from, Vector3 to, Vector3 into) {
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
            if (!level.inside(Ground.tile(f), Ground.tile(g))) break;
            if (!Float.isNaN(level.blockTopAt(f, g, h))) return new BeamPath(new Vector3(from), free, new Vector3(f, g, h));
            free.set(f, g, h);
        }
        return new BeamPath(new Vector3(from), free, null);
    }

    /**
     * Whether it goes through {@code body}, standing at {@code feet}.
     */
    boolean touches(Vector3 feet, Hitbox body) {
        return !Float.isNaN(body.entered(from, to, feet));
    }

    /**
     * What it strikes: all it goes through, and the block that stops it.
     */
    StruckArea struck() {
        return (feet, body) -> touches(feet, body) || into != null && StruckArea.at(into).reaches(feet, body);
    }
}
