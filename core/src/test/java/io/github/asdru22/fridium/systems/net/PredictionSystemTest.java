package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent.PendingInput;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PredictionSystemTest {
    private static final Level LEVEL = Level.parse(
        "########",
        "#P.....#",
        "#......#",
        "########");
    private final World world = new World().addSystem(new PredictionSystem(LEVEL));
    private final PredictionComponent p = new PredictionComponent();
    private final TransformComponent t = new TransformComponent(2, 1, Level.FLOOR_H);
    private final Entity hero = world.spawn()
        .addComponent(PredictionComponent.class, p)
        .addComponent(TransformComponent.class, t)
        .addComponent(WasdMovementComponent.class, new WasdMovementComponent(4));

    private void start() {
        p.started = true;
        p.pos.set(t.pos);
        p.serverPos.set(t.pos);
    }

    /**
     * Walks along f for a tenth of a second: 0.4 tiles.
     */
    private static PendingInput right(int seq) {
        return new PendingInput(seq, 1, 0, false, 0.1f);
    }

    /**
     * A snapshot puts the hero at f, having applied inputs up to ack.
     */
    private void snapshot(float f, int ack) {
        p.serverPos.set(f, 1, Level.FLOOR_H);
        p.ack = ack;
        p.fresh = true;
    }

    @Test
    void nothingMovesBeforeTheFirstSnapshot() {
        p.pending.add(right(1));
        world.update(0);
        assertEquals(2, t.pos.x);
    }

    @Test
    void anInputMovesTheHeroOnceAtOnce() {
        start();
        p.pending.add(right(1));
        world.update(0);
        assertEquals(2.4f, t.pos.x, 1e-5f);
        world.update(0);
        assertEquals(2.4f, t.pos.x, 1e-5f, "not applied twice");
    }

    @Test
    void aHeroBehindItsGuardFacesItsAimAndNotItsWalk() {
        var facing = new FacingComponent(Direction.DOWN_LEFT);
        var aim = new AimComponent();
        aim.dir.set(-1, 0);
        hero.addComponent(FacingComponent.class, facing).addComponent(AimComponent.class, aim);
        start();
        p.pending.add(right(1));
        world.update(0);
        assertEquals(Direction.UP_RIGHT, facing.direction, "where it walks");
        hero.addComponent(FaceAimComponent.class, new FaceAimComponent());
        world.update(0);
        assertEquals(Direction.DOWN_LEFT, facing.direction);
    }

    @Test
    void aSnapshotDropsAppliedInputsAndReplaysTheRest() {
        start();
        for (int seq = 1; seq <= 3; seq++) p.pending.add(right(seq));
        world.update(0);
        snapshot(2.8f, 2);
        world.update(0);

        assertEquals(1, p.pending.size);
        assertEquals(3, p.pending.first().seq());
        assertEquals(3.2f, p.pos.x, 1e-5f);
        assertEquals(3.2f, t.pos.x, 1e-5f, "server agreed, so no correction");
    }

    /**
     * The server dashes the hero at 10 tiles per second for {@code left} seconds more.
     */
    private void dashing(float left) {
        p.serverVel.set(10, 0, 0);
        p.serverDashLeft = left;
    }

    @Test
    void aDashIsReplayedOnlyForTheTimeItHasLeft() {
        start();
        p.pending.add(right(1));
        p.pending.add(right(2));
        dashing(0.15f);
        snapshot(2, 0);
        world.update(0);
        // 0.15 s of dash, then 0.05 s of walking.
        assertEquals(3.7f, p.pos.x, 1e-4f);

        p.pending.add(right(3));
        world.update(0);
        assertEquals(4.1f, p.pos.x, 1e-4f, "walks on with no newer snapshot");
    }

    @Test
    void aSmallCorrectionSlidesAndFades() {
        start();
        snapshot(2.5f, 0);
        world.update(0);
        assertEquals(2.5f, p.pos.x, 1e-5f);
        assertEquals(2, t.pos.x, 1e-5f, "still drawn where it was");
        world.update(1);
        assertEquals(2.5f, t.pos.x, 1e-4f);
    }

    @Test
    void aBigCorrectionJumps() {
        start();
        snapshot(5, 0);
        world.update(0);
        assertEquals(5, t.pos.x, 1e-5f);
    }

    @Test
    void aDyingHeroFollowsTheServer() {
        start();
        hero.addComponent(DyingComponent.class, new DyingComponent());
        p.pending.add(right(1));
        p.serverPos.set(3, 1, Level.FLOOR_H);
        world.update(0);
        assertEquals(3, t.pos.x);
        assertEquals(0, p.pending.size);
    }
}
