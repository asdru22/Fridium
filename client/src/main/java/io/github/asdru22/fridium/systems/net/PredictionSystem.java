package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent.PendingInput;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Movement;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;

/**
 * Client side: predicts the client's own hero, the one with {@link PredictionComponent}, so it moves on the frame a key
 * is pressed.
 * <ul>
 * <li>Each new input is run through {@link Movement#step}, the movement code the server runs too: walking at the
 * {@link WasdMovementComponent} speed through the {@link Level}, jumping with {@link JumpComponent}, from the ground
 * or as often in the air as it says, and falling under {@link GravityComponent} onto the ground.</li>
 * <li>When a snapshot arrives, prediction restarts from the server's position and replays the inputs the server has
 * not applied yet, dropping the rest. The gap between the old and the new prediction becomes an offset that fades
 * over a few frames; a gap wider than {@link #SNAP} tiles, after a teleport for instance, is jumped at once.</li>
 * <li>While the server dashes the hero, the replay moves at the dash velocity instead of the input, for as long as
 * the dash has left.</li>
 * <li>Knockback is not predicted: it shows up as a correction.</li>
 * <li>A dying hero follows the server.</li>
 * </ul>
 * Also turns the hero toward its predicted movement, or its aim with a {@link FaceAimComponent}, except during an attack,
 * which keeps the server's facing. Add it
 * after {@link ClientInputSystem}.
 */
public final class PredictionSystem implements GameSystem {
    /**
     * Corrections wider than this, in tiles, jump instead of sliding.
     */
    private static final float SNAP = 1.5f;
    /**
     * Share per second of the correction offset that fades away.
     */
    private static final float SMOOTHING = 15;

    private final Vector3 before = new Vector3();
    private final Level level;

    /**
     * Predicts against {@code level}, which must be the server's, or the hero walks where the server stops it.
     */
    public PredictionSystem(Level level) {
        this.level = level;
    }

    private static void face(Entity e, PredictionComponent p) {
        e.getComponent(FacingComponent.class).ifPresent(f -> {
            if (e.getComponent(AnimatorComponent.class).map(AnimatorComponent::oneShot).orElse(false)) {
                f.direction = p.serverFacing;
                return;
            }
            var aim = e.getComponent(AimComponent.class);
            if (aim.isPresent() && e.hasComponent(FaceAimComponent.class)) {
                f.faceWorld(aim.get().dir);
                return;
            }
            f.direction = f.direction.towardWorld(p.vel.x, p.vel.y);
        });
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PredictionComponent.class, TransformComponent.class, (e, p, t) -> {
            if (!p.started) return;
            if (e.hasComponent(DyingComponent.class)) {
                // Death takes the controls away on the server, so there is nothing to predict.
                p.pending.clear();
                p.applied = 0;
                p.dashLeft = 0;
                p.air.used = p.serverAirJumps;
                p.pos.set(p.serverPos);
                p.vel.set(p.serverVel);
                p.offset.setZero();
            } else {
                predict(e, p);
                p.offset.scl((float) Math.exp(-SMOOTHING * delta));
            }
            t.pos.set(p.pos).add(p.offset);
            e.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(p.vel));
            face(e, p);
        });
    }

    private void predict(Entity e, PredictionComponent p) {
        var params = Movers.of(e);
        // Step the old prediction through the inputs added since last frame.
        for (; p.applied < p.pending.size; p.applied++) step(p, p.pending.get(p.applied), params);
        if (!p.fresh) return;
        p.fresh = false;

        before.set(p.pos);
        int acked = 0;
        while (acked < p.pending.size && p.pending.get(acked).seq() <= p.ack) acked++;
        if (acked > 0) p.pending.removeRange(0, acked - 1);
        p.pos.set(p.serverPos);
        p.vel.set(p.serverVel);
        p.dashLeft = p.serverDashLeft;
        p.air.used = p.serverAirJumps;
        p.dashVel.set(p.serverVel.x, p.serverVel.y);
        for (var in : p.pending) step(p, in, params);
        p.applied = p.pending.size;

        before.sub(p.pos);
        if (before.len() > SNAP) p.offset.setZero();
        else p.offset.add(before);
    }

    /**
     * Moves the prediction by one input through {@link Movement#step}, as the server moves the hero: what is left of a
     * dash first, then walking for the rest of the input's time.
     */
    private void step(PredictionComponent p, PendingInput in, Movement.Params params) {
        float dashed = Math.min(p.dashLeft, in.dt());
        if (dashed > 0) {
            Movement.step(level, p.pos, p.vel, in.moveF(), in.moveG(), in.jump(), p.air, p.dashVel, dashed, params);
            p.dashLeft -= dashed;
            if (dashed >= in.dt()) return;
        }
        boolean jump = in.jump() && dashed <= 0;
        Movement.step(level, p.pos, p.vel, in.moveF(), in.moveG(), jump, p.air, null, in.dt() - dashed, params);
    }
}
