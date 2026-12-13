package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/** The screen direction an entity looks in. {@link io.github.asdru22.fridium.systems.FacingSystem} updates it. */
public final class FacingComponent implements Component {
	public Direction direction;

	public FacingComponent(Direction direction) {
		this.direction = direction;
	}

	/**
	 * The four diagonal directions on screen. The atlas only has front-facing (down-right) and rear-facing (up-right)
	 * frames; the left-facing directions draw those frames mirrored.
	 */
	public enum Direction {
		DOWN_LEFT(false, false),
		DOWN_RIGHT(false, true),
		UP_LEFT(true, false),
		UP_RIGHT(true, true);

		public final boolean back;
		public final boolean right;

		Direction(boolean back, boolean right) {
			this.back = back;
			this.right = right;
		}

		/** True when the atlas frames must be mirrored to look this way. */
		public boolean flip() {
			return !right;
		}

		static Direction of(boolean back, boolean right) {
			return back ? (right ? UP_RIGHT : UP_LEFT) : (right ? DOWN_RIGHT : DOWN_LEFT);
		}

		/**
		 * The direction for a movement on screen. When the movement is straight along one screen axis, the other
		 * half of the current direction is kept, so walking straight up does not snap between left and right.
		 */
		public Direction toward(float screenX, float screenY) {
			boolean newBack = screenY > 0 || (screenY == 0 && back);
			boolean newRight = screenX > 0 || (screenX == 0 && right);
			return of(newBack, newRight);
		}
	}
}
