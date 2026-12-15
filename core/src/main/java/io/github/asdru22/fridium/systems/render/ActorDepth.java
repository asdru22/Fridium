package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.physics.Collision;

/**
 * Sorting depth of an actor among the level's blocks. A single point's depth is not enough: an actor standing in
 * front of a wall two blocks tall sorts before the wall's upper block, which then hides its head, more of it as it
 * jumps. So the actor is compared, as a box {@link Collision#RADIUS} tiles from its position, with every raised block
 * whose sprite overlaps its own: it is in front of a block when it is above the block's top or wholly nearer the
 * camera along one of the view's axes, and behind it otherwise. Its depth is then kept after every block it is in
 * front of and before every block it is behind.
 */
final class ActorDepth {
    /**
     * Tiles around the actor's whose blocks may overlap its sprite.
     */
    private static final int REACH = 2;
    /**
     * Sprite sizes in pixels: blocks are 16x16, actors 16x17.
     */
    private static final float SPRITE_W = 16, BLOCK_H = 16, ACTOR_H = 17;
    /**
     * Depth kept between the actor and the blocks around it; more than {@link RenderSystem}'s piece offset, so the
     * actor still comes after a shadow piece on the block it is moved past.
     */
    private static final float GAP = 0.02f;

    private final Level level;
    private final IsoView view;
    private final Vector2 actor = new Vector2();
    private final Vector2 block = new Vector2();

    ActorDepth(Level level, IsoView view) {
        this.level = level;
        this.view = view;
    }

    /**
     * Depth to draw an actor at {@code pos} with: its own, moved only as far as the blocks around it need.
     */
    float of(Vector3 pos) {
        float own = view.depth(pos);
        view.toView(pos.x, pos.y, actor);
        float ax = Iso.screenX(actor.x, actor.y), ay = Iso.screenY(actor.x, actor.y, pos.z);
        float after = Float.NEGATIVE_INFINITY, before = Float.POSITIVE_INFINITY;
        int f0 = Level.tile(pos.x), g0 = Level.tile(pos.y);
        for (int tf = f0 - REACH; tf <= f0 + REACH; tf++) {
            for (int tg = g0 - REACH; tg <= g0 + REACH; tg++) {
                view.toView(tf, tg, block);
                float h = 0;
                for (var def : level.column(tf, tg)) {
                    float bottom = h;
                    h += def.height();
                    // The floor block is drawn before every actor anyway, and hidden blocks are not drawn.
                    if (bottom == 0 || def.hidden()) continue;
                    float bx = Iso.screenX(block.x, block.y), by = Iso.screenY(block.x, block.y, bottom);
                    if (Math.abs(bx - ax) >= SPRITE_W || by >= ay + ACTOR_H || by + BLOCK_H <= ay) continue;
                    float depth = Iso.depth(block.x, block.y, bottom);
                    if (inFront(pos.z, bottom + def.height())) after = Math.max(after, depth);
                    else before = Math.min(before, depth);
                }
            }
        }
        // Blocks that disagree leave the actor where it is.
        if (after >= before) return own;
        if (own <= after) return Math.min(after + GAP, (after + before) / 2);
        if (own >= before) return Math.max(before - GAP, (after + before) / 2);
        return own;
    }

    /**
     * Whether the actor, at height {@code z}, is in front of the block last turned into view space, whose top is at
     * {@code top}. Smaller view f and g are nearer the camera.
     */
    private boolean inFront(float z, float top) {
        return z >= top - Collision.EPSILON
            || actor.x + Collision.RADIUS <= block.x - 0.5f + Collision.EPSILON
            || actor.y + Collision.RADIUS <= block.y - 0.5f + Collision.EPSILON;
    }
}
