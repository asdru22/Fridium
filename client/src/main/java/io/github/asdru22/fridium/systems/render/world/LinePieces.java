package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines that hang over the ground this frame: ropes of grappling hooks and beams of light. Each is cut into short
 * pieces, and each piece is placed among the actors and blocks as an actor under it would be, so the line passes behind
 * some and in front of others. Each frame, {@link #clear}, {@link #add} every line before {@link ActorDepth#arrange},
 * then {@link #queue} them after it.
 */
final class LinePieces {
    /**
     * Longest piece, in tiles.
     */
    private static final float PIECE = 0.5f;
    /**
     * Tiles from a block where a piece beside it is placed: as near as an actor gets, as one any nearer would count as
     * behind it.
     */
    private static final float CLEAR = Hitbox.ACTOR.radius() + 0.02f;

    private final Level level;
    private final List<Piece> pieces = new ArrayList<>();

    LinePieces(Level level) {
        this.level = level;
    }

    void clear() {
        pieces.clear();
    }

    /**
     * The line between {@code from} and {@code to}, both {@code height} blocks over the ground, drawn by {@code look}.
     */
    void add(Vector3 from, Vector3 to, float height, Look look, ActorDepth depths) {
        int count = Math.max(1, MathUtils.ceil(from.dst(to) / PIECE));
        for (int i = 0; i < count; i++) {
            var under = new Vector3(from).lerp(to, (i + 0.5f) / count);
            under.z = standing(under, height);
            clearOfBlocks(under);
            depths.add(under, Hitbox.ACTOR);
            pieces.add(new Piece(from, to, (float) i / count, (i + 1f) / count, look, under));
        }
    }

    void queue(ActorDepth depths, List<WorldDrawable> queue) {
        for (var p : pieces) queue.add(p.look.piece(p.from, p.to, p.start, p.end, depths.of(p.under)));
    }

    /**
     * How high an actor under {@code on}, a point of a line {@code height} blocks over the ground, stands: that much
     * lower, but on top of the blocks a line that rises or falls comes closer to.
     */
    private float standing(Vector3 on, float height) {
        float ground = level.floorAt(on.x, on.y, on.z);
        return Float.isNaN(ground) ? on.z - height : Math.max(on.z - height, ground);
    }

    /**
     * Moves {@code at} away from the blocks right beside it that rise over a step, to where an actor could stand.
     */
    private void clearOfBlocks(Vector3 at) {
        int f = Ground.tile(at.x), g = Ground.tile(at.y);
        for (int df = -1; df <= 1; df++) {
            for (int dg = -1; dg <= 1; dg++) {
                if (df == 0 && dg == 0 || !rises(f + df, g + dg, at.z)) continue;
                if (df > 0) at.x = Math.min(at.x, f + 0.5f - CLEAR);
                else if (df < 0) at.x = Math.max(at.x, f - 0.5f + CLEAR);
                else if (dg > 0) at.y = Math.min(at.y, g + 0.5f - CLEAR);
                else at.y = Math.max(at.y, g - 0.5f + CLEAR);
            }
        }
    }

    private boolean rises(int f, int g, float h) {
        return !Float.isNaN(level.blockTop(f, g, h + Collision.STEP_UP + Collision.EPSILON));
    }

    /**
     * How one kind of line is drawn.
     */
    interface Look {
        /**
         * The piece from {@code start} to {@code end} of the way between {@code from} and {@code to}, 0 to 1.
         */
        WorldDrawable piece(Vector3 from, Vector3 to, float start, float end, float depth);
    }

    private record Piece(Vector3 from, Vector3 to, float start, float end, Look look, Vector3 under) {
    }
}
