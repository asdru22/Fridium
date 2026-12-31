package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.blocks.BlockShape;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sorting depth of an actor among the level's blocks. A single point's depth is not enough: an actor standing in
 * front of a wall two blocks tall sorts before the wall's upper block, which then hides its head, more of it as it
 * jumps. So the actor is compared, as large as its {@link Hitbox}, with every raised block
 * whose sprite overlaps its own: it is in front of a block when it is above the block's top or wholly nearer the
 * camera, and behind it otherwise. Its depth is then kept after every block it is in
 * front of and before every block it is behind.
 * <p>
 * Actors are placed together, since moving each alone past the blocks beside a tall wall could put a farther one in
 * front of a nearer one: of two whose sprites overlap, the one nearer by its own depth stays in front, unless a block
 * is between them. Each frame, {@link #clear}, {@link #add} every actor, {@link #arrange}, then ask {@link #of}.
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
    /**
     * Depth kept between two actors that overlap, when one was moved past the other.
     */
    private static final float STEP = 0.001f;

    private final Level level;
    private final IsoView view;
    private final Vector2 actor = new Vector2();
    private final Vector2 block = new Vector2();
    /**
     * This frame's actors, by the position they were added with, and the same ones from back to front.
     */
    private final Map<Vector3, Placed> byPos = new IdentityHashMap<>();
    private final List<Placed> placed = new ArrayList<>();

    ActorDepth(Level level, IsoView view) {
        this.level = level;
        this.view = view;
    }

    /**
     * Forgets last frame's actors.
     */
    void clear() {
        byPos.clear();
        placed.clear();
    }

    /**
     * An actor of {@code body} at {@code pos}, which {@link #of} knows it by.
     */
    void add(Vector3 pos, Hitbox body) {
        var actor = amongBlocks(pos, body.radius());
        byPos.put(pos, actor);
        placed.add(actor);
    }

    /**
     * Puts the actors added in order among each other.
     */
    void arrange() {
        placed.sort(Comparator.comparingDouble(a -> a.own));
        for (int i = 1; i < placed.size(); i++) {
            var near = placed.get(i);
            for (int j = 0; j < i; j++) {
                var far = placed.get(j);
                if (far.depth >= near.depth && far.overlaps(near)) near.moveInFrontOf(far.depth);
            }
        }
    }

    /**
     * Depth to draw the actor {@linkplain #add added} with {@code pos} at.
     */
    float of(Vector3 pos) {
        return byPos.get(pos).depth;
    }

    /**
     * An actor at {@code pos} at its own depth, moved only as far as the blocks around it need.
     */
    private Placed amongBlocks(Vector3 pos, float radius) {
        float own = view.depth(pos);
        view.toView(pos.x, pos.y, actor);
        float ax = Iso.screenX(actor.x, actor.y), ay = Iso.screenY(actor.x, actor.y, pos.z);
        float after = Float.NEGATIVE_INFINITY, before = Float.POSITIVE_INFINITY;
        int f0 = Ground.tile(pos.x), g0 = Ground.tile(pos.y);
        for (int tf = f0 - REACH; tf <= f0 + REACH; tf++) {
            for (int tg = g0 - REACH; tg <= g0 + REACH; tg++) {
                view.toView(tf, tg, block);
                float h = 0;
                for (var state : level.column(tf, tg)) {
                    var def = state.block();
                    float bottom = h;
                    h += def.height();
                    // The floor block is drawn before every actor anyway, hidden blocks are not drawn, and a flat one,
                    // such as a bush, is walked through: whoever is nearer is in front.
                    if (bottom == 0 || def.hidden() || def.flat()) continue;
                    float bx = Iso.screenX(block.x, block.y), by = Iso.screenY(block.x, block.y, bottom);
                    if (Math.abs(bx - ax) >= SPRITE_W || by >= ay + ACTOR_H || by + BLOCK_H <= ay) continue;
                    float depth = Iso.depth(block.x, block.y, bottom);
                    if (inFront(pos.z, radius, bottom, def.shape())) after = Math.max(after, depth);
                    else before = Math.min(before, depth);
                }
            }
        }
        // Blocks that disagree leave the actor where it is.
        float depth = own;
        if (after < before) {
            if (own <= after) depth = Math.min(after + GAP, (after + before) / 2);
            else if (own >= before) depth = Math.max(before - GAP, (after + before) / 2);
        }
        return new Placed(ax, ay, own, before, depth);
    }

    /**
     * Whether the actor, at height {@code z}, is in front of the block last turned into view space, whose place starts
     * at {@code bottom}: above it, or with all its {@code radius} on the near side of it. Smaller view f and g are
     * nearer the camera. A {@code shape} that is a box on the middle of the tile stays one as the view turns.
     */
    private boolean inFront(float z, float radius, float bottom, BlockShape shape) {
        if (z >= bottom + shape.top() - Collision.EPSILON) return true;
        // Before the near corner it is nearer along both axes, though by less than its radius along each.
        float f = Math.max(0, block.x - shape.half() - actor.x), g = Math.max(0, block.y - shape.half() - actor.y);
        return Math.hypot(f, g) >= radius - Collision.EPSILON;
    }

    /**
     * An actor this frame: where its sprite is on screen, in pixels, its own depth and the one to draw it at.
     */
    private static final class Placed {
        private final float x, y, own;
        /**
         * Depth of the first block in front of it, infinite for none.
         */
        private final float before;
        private float depth;

        private Placed(float x, float y, float own, float before, float depth) {
            this.x = x;
            this.y = y;
            this.own = own;
            this.before = before;
            this.depth = depth;
        }

        private boolean overlaps(Placed other) {
            return Math.abs(x - other.x) < SPRITE_W && Math.abs(y - other.y) < ACTOR_H;
        }

        /**
         * Moves just past an actor at {@code other}, but never past the block in front of this one.
         */
        private void moveInFrontOf(float other) {
            float wanted = other + STEP;
            if (depth >= before || wanted < before) depth = wanted;
            else if (other < before) depth = (other + before) / 2;
        }
    }
}
