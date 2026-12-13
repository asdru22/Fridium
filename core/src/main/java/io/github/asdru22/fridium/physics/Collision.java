package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;

/**
 * How actors move through a {@link Level}, shared by the server's physics and the client's prediction so both agree.
 * Actors are boxes {@link #RADIUS} tiles from their position on each side. They walk up a step of at most
 * {@link #STEP_UP} blocks without jumping, fall off higher edges, and never enter a wall, whatever its height.
 */
public final class Collision {
	/** Blocks a walking actor climbs on its own: a half block. Higher steps, like a full block, take a jump. */
	public static final float STEP_UP = 0.5f;
	/** Half the width of an actor's footprint, in tiles. */
	public static final float RADIUS = 0.25f;
	/** How far above the ground, in tiles, still counts as standing on it. */
	public static final float EPSILON = 1e-3f;

	private Collision() {
	}

	/** Height an actor at (f, g) stands at: the highest top under its footprint, walls left out. */
	public static float ground(Level level, float f, float g) {
		float ground = Level.FLOOR_H;
		for (int tf = Level.tile(f - RADIUS); tf <= Level.tile(f + RADIUS); tf++) {
			for (int tg = Level.tile(g - RADIUS); tg <= Level.tile(g + RADIUS); tg++) {
				if (!level.solid(tf, tg)) ground = Math.max(ground, level.top(tf, tg));
			}
		}
		return ground;
	}

	public static boolean onGround(Level level, Vector3 pos) {
		return pos.z <= ground(level, pos.x, pos.y) + EPSILON;
	}

	/** True if an actor with its feet at height h fits at (f, g): no wall under its footprint and no step too high. */
	public static boolean fits(Level level, float f, float g, float h) {
		for (int tf = Level.tile(f - RADIUS); tf <= Level.tile(f + RADIUS); tf++) {
			for (int tg = Level.tile(g - RADIUS); tg <= Level.tile(g + RADIUS); tg++) {
				if (level.solid(tf, tg) || level.top(tf, tg) > h + STEP_UP + EPSILON) return false;
			}
		}
		return true;
	}

	/**
	 * Moves an actor by (df, dg) tiles, one axis at a time so it slides along walls. Returns a bit set of the axes that
	 * were blocked: 1 for f, 2 for g.
	 */
	public static int slide(Level level, Vector3 pos, float df, float dg) {
		int blocked = 0;
		if (df != 0) {
			if (fits(level, pos.x + df, pos.y, pos.z)) pos.x += df;
			else blocked |= 1;
		}
		if (dg != 0) {
			if (fits(level, pos.x, pos.y + dg, pos.z)) pos.y += dg;
			else blocked |= 2;
		}
		return blocked;
	}

	/**
	 * Moves an actor by its velocity for {@code dt} seconds, climbing low steps. One that {@code falls} drops off edges
	 * under its own velocity; one that does not sticks to the ground. Landing stops a fall, and hitting a wall stops
	 * movement along that axis. Gravity is up to the caller, before this.
	 */
	public static void move(Level level, Vector3 pos, Vector3 vel, float dt, boolean falls) {
		int blocked = slide(level, pos, vel.x * dt, vel.y * dt);
		if ((blocked & 1) != 0) vel.x = 0;
		if ((blocked & 2) != 0) vel.y = 0;
		pos.z += vel.z * dt;
		float ground = ground(level, pos.x, pos.y);
		if (!falls || pos.z <= ground) {
			pos.z = ground;
			vel.z = Math.max(vel.z, 0);
		}
	}
}
