package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent.PendingInput;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;

/**
 * Client side: predicts the client's own hero, the one with {@link PredictionComponent}, so it moves on the frame a key
 * is pressed.
 * <ul>
 * <li>Each new input is run through the same movement the server uses: walking at the
 * {@link WasdMovementComponent} speed through the {@link Level} with {@link Collision}, jumping from the ground with {@link JumpComponent},
 * and falling under {@link GravityComponent} onto the ground.</li>
 * <li>When a snapshot arrives, prediction restarts from the server's position and replays the inputs the server has
 * not applied yet, dropping the rest. The gap between the old and the new prediction becomes an offset that fades
 * over a few frames; a gap wider than {@link #SNAP} tiles, after a teleport for instance, is jumped at once.</li>
 * <li>While the server dashes the hero, the replay walks at the dash velocity instead of the input.</li>
 * <li>Knockback is not predicted: it shows up as a correction.</li>
 * <li>A dying hero follows the server.</li>
 * </ul>
 * Also turns the hero toward its predicted movement, except during an attack, which keeps the server's facing. Add it
 * after {@link ClientInputSystem}.
 */
public final class PredictionSystem implements GameSystem {
	/** Corrections wider than this, in tiles, jump instead of sliding. */
	private static final float SNAP = 1.5f;
	/** Share per second of the correction offset that fades away. */
	private static final float SMOOTHING = 15;
	private static final float EPSILON = 1e-3f;

	private final Vector3 before = new Vector3();
	private final Level level;

	/** Predicts against {@code level}, which must be the server's, or the hero walks where the server stops it. */
	public PredictionSystem(Level level) {
		this.level = level;
	}

	@Override
	public void update(World world, float delta) {
		world.eachEntity(PredictionComponent.class, TransformComponent.class, (e, p, t) -> {
			if (!p.started) return;
			if (e.hasComponent(DyingComponent.class)) {
				// Death takes the controls away on the server, so there is nothing to predict.
				p.pending.clear();
				p.applied = 0;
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
		// Step the old prediction through the inputs added since last frame.
		for (; p.applied < p.pending.size; p.applied++) step(e, p, p.pending.get(p.applied));
		if (!p.fresh) return;
		p.fresh = false;

		before.set(p.pos);
		int acked = 0;
		while (acked < p.pending.size && p.pending.get(acked).seq() <= p.ack) acked++;
		if (acked > 0) p.pending.removeRange(0, acked - 1);
		p.pos.set(p.serverPos);
		p.vel.set(p.serverVel);
		for (var in : p.pending) step(e, p, in);
		p.applied = p.pending.size;

		before.sub(p.pos);
		if (before.len() > SNAP) p.offset.setZero();
		else p.offset.add(before);
	}

	/** Moves the prediction by one input, in the same order as the server's systems: input, then gravity and motion. */
	private void step(Entity e, PredictionComponent p, PendingInput in) {
		if (p.dashing) {
			p.vel.x = p.serverVel.x;
			p.vel.y = p.serverVel.y;
		} else {
			float speed = e.getComponent(WasdMovementComponent.class).map(WasdMovementComponent::speed).orElse(0f);
			p.vel.x = in.moveF() * speed;
			p.vel.y = in.moveG() * speed;
		}
		if (in.jump() && Collision.onGround(level, p.pos))
			e.getComponent(JumpComponent.class).ifPresent(j -> p.vel.z = j.speed());
		p.vel.z -= e.getComponent(GravityComponent.class).map(GravityComponent::accel).orElse(0f) * in.dt();
		Collision.move(level, p.pos, p.vel, in.dt(), true);
	}

	private static void face(Entity e, PredictionComponent p) {
		e.getComponent(FacingComponent.class).ifPresent(f -> {
			if (e.getComponent(AnimatorComponent.class).map(AnimatorComponent::oneShot).orElse(false)) {
				f.direction = p.serverFacing;
				return;
			}
			// Same projection as Iso.toScreen, without the height: screen x follows f - g, screen y follows f + g.
			float screenX = clean(p.vel.x - p.vel.y);
			float screenY = clean(p.vel.x + p.vel.y);
			if (screenX != 0 || screenY != 0) f.direction = f.direction.toward(screenX, screenY);
		});
	}

	private static float clean(float v) {
		return Math.abs(v) < EPSILON ? 0 : v;
	}
}
