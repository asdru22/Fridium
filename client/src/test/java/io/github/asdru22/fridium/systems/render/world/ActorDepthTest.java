package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ActorDepthTest {
    private static final int SIZE = 12, WALL = 6;

    /**
     * Grass with a wall {@code blocks} high along g = {@link #WALL}, behind lower g in the unturned view.
     */
    private static Level wall(int blocks) {
        var level = Level.builder(SIZE, SIZE);
        var stack = new ArrayList<>(Blocks.stack(Blocks.GRASS));
        for (int i = 0; i < blocks; i++) stack.add(Blocks.WALL.state());
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++) level.column(f, g, g == WALL ? stack : Blocks.stack(Blocks.GRASS));
        return level.build();
    }

    @Test
    void actorsInFrontOfAWallKeepTheirOrder() {
        for (int blocks = 1; blocks <= 4; blocks++) {
            var level = wall(blocks);
            var view = new IsoView(0, 0);
            var depths = new ActorDepth(level, view);
            var rng = new SplittableRandom(blocks);
            for (int round = 0; round < 300; round++) {
                var actors = new ArrayList<Vector3>();
                for (int i = 0; i < 6; i++) actors.add(new Vector3(4 + 2 * rng.nextFloat(), 3.5f + 1.65f * rng.nextFloat(),
                    Level.FLOOR_H));
                depths.clear();
                actors.forEach(at -> depths.add(at, Hitbox.ACTOR));
                depths.arrange();
                for (var a : actors)
                    for (var b : actors)
                        if (overlap(a, b) && view.depth(a) < view.depth(b))
                            assertTrue(depths.of(a) < depths.of(b), blocks + " blocks: " + a + " behind " + b);
            }
        }
    }

    @Test
    void anActorBehindAWallStaysBehindItNextToOneInFront() {
        var view = new IsoView(0, 0);
        var depths = new ActorDepth(wall(3), view);
        var behind = new Vector3(5, WALL + 1, Level.FLOOR_H);
        var front = new Vector3(5, WALL - 1, Level.FLOOR_H);
        depths.add(front, Hitbox.ACTOR);
        depths.add(behind, Hitbox.ACTOR);
        depths.arrange();
        assertTrue(depths.of(behind) < view.depth(5, WALL, 1));
        assertTrue(depths.of(front) > view.depth(5, WALL, 2), "in front of the block beside its head");
    }

    /**
     * A round body before the near corner of a block touches it nowhere, though it is nearer by less than its radius along
     * either axis.
     */
    @Test
    void anActorAtTheNearCornerOfABlockIsInFrontOfIt() {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) level.column(f, g, Blocks.stack(Blocks.GRASS));
        var view = new IsoView(0, 0);
        var depths = new ActorDepth(level.column(5, 5, Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.WALL)).build(), view);
        for (float times : new float[]{1, 1.7f}) {
            var body = Hitbox.ACTOR.scaled(times);
            float off = 0.5f + body.radius() * 0.72f;
            var at = new Vector3(5 - off, 5 - off, Level.FLOOR_H);
            depths.clear();
            depths.add(at, body);
            depths.arrange();
            assertTrue(depths.of(at) > view.depth(5, 5, 2), "size " + times);
        }
    }

    /**
     * One walks through it, so it neither pushes the actor in front of it nor behind.
     */
    @Test
    void aBushLeavesActorsAtTheirOwnDepth() {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++) level.column(f, g, Blocks.stack(Blocks.GRASS, Blocks.BUSH));
        var view = new IsoView(0, 0);
        var depths = new ActorDepth(level.build(), view);
        for (float g = 4.6f; g < 5.5f; g += 0.2f) {
            var actor = new Vector3(5.1f, g, Level.FLOOR_H);
            depths.clear();
            depths.add(actor, Hitbox.ACTOR);
            depths.arrange();
            assertEquals(view.depth(actor), depths.of(actor));
        }
    }

    @Test
    void anActorBesideATrunkIsInFrontOfItAndBehindItsLeaves() {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) level.column(f, g, Blocks.stack(Blocks.GRASS));
        var view = new IsoView(0, 0);
        var depths = new ActorDepth(level.column(5, 5, Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES)).build(), view);
        // On the tree's own tile: nearer the camera than the trunk, then farther.
        var near = new Vector3(5, 4.52f, Level.FLOOR_H);
        depths.add(near, Hitbox.ACTOR);
        depths.arrange();
        assertTrue(depths.of(near) > view.depth(5, 5, 1));
        assertTrue(depths.of(near) < view.depth(5, 5, 2), "the leaves hang over it");
        depths.clear();
        var far = new Vector3(5, 5.48f, Level.FLOOR_H);
        depths.add(far, Hitbox.ACTOR);
        depths.arrange();
        assertTrue(depths.of(far) < view.depth(5, 5, 1));
    }

    private static boolean overlap(Vector3 a, Vector3 b) {
        return Math.abs(Iso.screenX(a.x, a.y) - Iso.screenX(b.x, b.y)) < 16
            && Math.abs(Iso.screenY(a.x, a.y, a.z) - Iso.screenY(b.x, b.y, b.z)) < 17;
    }
}
