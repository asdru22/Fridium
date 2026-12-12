package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/**
 * The area an attack covers, on the horizontal plane, relative to the attacker. Every target inside is hit.
 * Add a record here for each new shape.
 */
public sealed interface AttackShape permits AttackShape.Arc, AttackShape.Line {

	/**
	 * @param offset target position minus attacker position, in tiles
	 * @param aim    unit vector of the attack direction
	 * @param radius size of the target in tiles; it is hit if any part of it is inside the shape
	 */
	boolean hits(Vector2 offset, Vector2 aim, float radius);

	/** A sweep: everything within {@code range} tiles and {@code degrees} wide, centred on the aim. */
	record Arc(float range, float degrees) implements AttackShape {
		@Override
		public boolean hits(Vector2 offset, Vector2 aim, float radius) {
			float dist = offset.len();
			if (dist > range + radius) return false;
			if (dist <= radius) return true; // overlapping the attacker
			float angle = (float) Math.acos(MathUtils.clamp(offset.dot(aim) / dist, -1f, 1f));
			// The target's own width widens the arc a little at short distances.
			float slack = (float) Math.asin(radius / dist);
			return angle <= degrees * MathUtils.degRad / 2 + slack;
		}
	}

	/** A pierce: everything in a straight band {@code length} tiles long and {@code width} tiles wide. */
	record Line(float length, float width) implements AttackShape {
		@Override
		public boolean hits(Vector2 offset, Vector2 aim, float radius) {
			float along = offset.dot(aim);
			float across = Math.abs(offset.crs(aim));
			return along >= -radius && along <= length + radius && across <= width / 2 + radius;
		}
	}
}
