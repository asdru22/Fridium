package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent.PendingInput;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.AirJumps;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.Movement;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The own hero, its client some ticks away from the server, on a level that changes: a server that applies one input a
 * tick and a client that predicts, with every message taking {@link #lag} ticks each way.
 */
class LevelChangePredictionTest {
    private static final int TICKS = 150, CHANGED = 40;
    private static final float SPEED = 4, GRAVITY = 30, STEP = SPEED * Network.TICK;

    private record State(Vector3 pos, Vector3 vel, int ack) {
    }

    /**
     * Where the hero was on each frame: drawn by the client, and on the server.
     */
    private record Run(List<Vector3> drawn, Vector3 server) {
        /**
         * The farthest it was drawn going back against its walk along f in one frame.
         */
        float back() {
            float back = 0;
            for (int i = 1; i < drawn.size(); i++) back = Math.max(back, drawn.get(i - 1).x - drawn.get(i).x);
            return back;
        }

        float farthestStep() {
            float step = 0;
            for (int i = 1; i < drawn.size(); i++) step = Math.max(step, drawn.get(i).x - drawn.get(i - 1).x);
            return step;
        }
    }

    /**
     * Walks a hero from ({@code from}, 1) at height {@code h} along f for {@code walked} ticks on {@code map}, whose tile
     * (4, 1) becomes {@code after} on the server at tick {@link #CHANGED}. The client hears of it {@code lag} ticks
     * later, just before that tick's snapshot, as a milestone.
     */
    private static Run walk(Level map, int lag, float from, float h, int walked, BlockDef... after) {
        var change = new TileChange(4, 1, Blocks.stack(after));
        Level server = map.copy(), client = map.copy();
        var params = new Movement.Params(SPEED, 0, 0, GRAVITY, Hitbox.ACTOR);
        Vector3 pos = new Vector3(from, 1, h), vel = new Vector3();
        var p = new PredictionComponent();
        var t = new TransformComponent(from, 1, h);
        var world = new World().addSystem(new PredictionSystem(client));
        world.spawn().addComponent(PredictionComponent.class, p)
            .addComponent(TransformComponent.class, t)
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent(SPEED))
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY));
        p.started = true;
        p.pos.set(pos);
        p.serverPos.set(pos);

        var states = new ArrayList<State>();
        var drawn = new ArrayList<Vector3>();
        for (int tick = 0; tick < TICKS; tick++) {
            // Server: the input the client sent lag ticks ago.
            if (tick == CHANGED) server.change(change);
            int seq = tick - lag;
            Movement.step(server, pos, vel, seq >= 0 && seq < walked ? 1 : 0, 0, false, new AirJumps(), null, Network.TICK, params);
            states.add(new State(pos.cpy(), vel.cpy(), seq));

            // Client: this frame's input, and what the server sent lag ticks ago.
            if (tick == CHANGED + lag) client.change(change);
            int heard = tick - lag;
            if (heard >= 0 && heard % Network.SNAPSHOT_EVERY == 0) {
                var s = states.get(heard);
                p.serverPos.set(s.pos);
                p.serverVel.set(s.vel);
                p.ack = s.ack;
                p.fresh = true;
            }
            p.pending.add(new PendingInput(tick, tick < walked ? 1 : 0, 0, false, Network.TICK));
            world.update(Network.TICK);
            drawn.add(t.pos.cpy());
        }
        return new Run(drawn, pos);
    }

    private static Level map(BlockDef... middle) {
        var b = Level.builder(12, 3);
        for (int f = 0; f < 12; f++) for (int g = 0; g < 3; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.column(4, 1, Blocks.stack(middle)).build();
    }

    /**
     * The hero pushes against the pillar as it falls: held for the lag, then on, never back. Up to a third of a second
     * there and back; past {@link PredictionSystem}'s snap, 1.5 tiles of walking, it jumps ahead instead of sliding.
     */
    @Test
    void aHeroWalksOnWhereAPillarStood() {
        for (int lag : new int[]{0, 1, 3, 6, 10}) {
            var run = walk(map(Blocks.GRASS, Blocks.WALL, Blocks.WALL, Blocks.BARRIER), lag, 2, Level.FLOOR_H,
                TICKS - 30, Blocks.GRASS);
            assertTrue(run.server.x > 5, "the server let it through");
            assertEquals(0, run.server.dst(run.drawn.getLast()), 0.01f, "ends where the server says, lag " + lag);
            assertTrue(run.back() < 1e-4f, "never back, lag " + lag + ": " + run.back());
            // What the server walked it ahead meanwhile is slid over, not jumped: under four tenths of a tile a frame.
            assertTrue(run.farthestStep() < STEP + 0.4f, "lag " + lag + ": " + run.farthestStep());
            for (var at : run.drawn) assertEquals(Level.FLOOR_H, at.z, 1e-3f, "never lifted onto the pillar");
        }
    }

    /**
     * The hero is on a tile of a plateau as it sinks: standing there, it falls to the floor as the server's does, and
     * walking on it goes over the gap or into it, whichever the server says.
     */
    @Test
    void aHeroOnASinkingHillLandsWithTheServer() {
        var hill = new BlockDef[]{Blocks.DIRT, Blocks.DIRT, Blocks.GRASS};
        var b = Level.builder(12, 3);
        for (int f = 0; f < 12; f++) for (int g = 0; g < 3; g++) b.column(f, g, Blocks.stack(hill));
        var plateau = b.build();
        for (int lag : new int[]{0, 3, 6}) {
            var standing = walk(plateau, lag, 4, 3, 0, Blocks.GRASS);
            assertEquals(Level.FLOOR_H, standing.server.z, 1e-3f);
            assertEquals(0, standing.server.dst(standing.drawn.getLast()), 0.01f, "lag " + lag);
            for (int i = 1; i < standing.drawn.size(); i++)
                assertTrue(standing.drawn.get(i).z <= standing.drawn.get(i - 1).z + 1e-3f, "never back up, lag " + lag);

            for (float from = 1; from < 2.5f; from += 0.1f) {
                var walking = walk(plateau, lag, from, 3, TICKS - 30, Blocks.GRASS);
                assertEquals(0, walking.server.dst(walking.drawn.getLast()), 0.01f, "from " + from + ", lag " + lag);
            }
        }
    }

    /**
     * A block appears where the hero stands, or as it walks there: it is lifted, by the client as by the server.
     */
    @Test
    void aHeroIsLiftedByABlockThatAppears() {
        for (int lag : new int[]{0, 3, 6}) {
            var standing = walk(map(Blocks.GRASS), lag, 4, Level.FLOOR_H, 0, Blocks.DIRT, Blocks.GRASS);
            assertEquals(Level.FLOOR_H + 1, standing.server.z, 1e-3f);
            assertEquals(0, standing.server.dst(standing.drawn.getLast()), 0.01f, "lag " + lag);

            for (float from = 1; from < 2.5f; from += 0.1f) {
                var walking = walk(map(Blocks.GRASS), lag, from, Level.FLOOR_H, TICKS - 30, Blocks.DIRT, Blocks.GRASS);
                assertEquals(0, walking.server.dst(walking.drawn.getLast()), 0.01f, "from " + from + ", lag " + lag);
            }
        }
    }
}
