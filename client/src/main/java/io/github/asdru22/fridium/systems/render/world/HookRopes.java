package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.List;

/**
 * The ropes of the grappling hooks out this frame. Each is cut into short pieces, and each piece is placed among the
 * actors and blocks as an actor under it would be, so the rope passes behind some and in front of others. Each frame,
 * {@link #clear}, {@link #add} every rope before {@link ActorDepth#arrange}, then {@link #queue} them after it.
 */
final class HookRopes {
    /**
     * Longest piece, in tiles.
     */
    private static final float PIECE = 0.5f;
    /**
     * Tiles from the hook where its last piece is placed: as near the block it holds as an actor gets, as one any nearer
     * would count as behind it.
     */
    private static final float SHORT = Collision.RADIUS + 0.02f;

    private final List<Piece> pieces = new ArrayList<>();

    void clear() {
        pieces.clear();
    }

    /**
     * The rope from a hero with its feet at {@code hero} to its hook at {@code head}.
     */
    void add(Vector3 hero, Vector3 head, ActorDepth depths) {
        var hand = new Vector3(hero.x, hero.y, hero.z + HookComponent.HEIGHT);
        float length = hand.dst(head);
        int count = Math.max(1, MathUtils.ceil(length / PIECE));
        float last = length <= SHORT ? 0 : 1 - SHORT / length;
        for (int i = 0; i < count; i++) {
            var under = new Vector3(hand).lerp(head, Math.min((i + 0.5f) / count, last));
            under.z -= HookComponent.HEIGHT;
            depths.add(under);
            pieces.add(new Piece(hand, new Vector3(head), (float) i / count, (i + 1f) / count, under));
        }
    }

    void queue(ActorDepth depths, List<WorldDrawable> queue) {
        for (var p : pieces) queue.add(new HookDraw(p.hand, p.head, p.from, p.to, depths.of(p.under)));
    }

    private record Piece(Vector3 hand, Vector3 head, float from, float to, Vector3 under) {
    }
}
