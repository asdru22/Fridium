package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Shows a health bar under the entity while the cursor is over it and for {@link #SHOW_AFTER_HIT} seconds after it
 * is hit. Lost health first shows as a light "trail" that drains after a short delay, so each hit reads clearly.
 * Give it to enemies, not the player. {@link io.github.asdru22.fridium.systems.HealthBarSystem} updates and draws it.
 */
public final class HealthBarComponent implements Component {
	public static final float SHOW_AFTER_HIT = 2.5f;
	/** Seconds to fade in or out. */
	private static final float FADE = 0.2f;
	/** Seconds the trail waits after a hit before draining, and the fraction of the bar it drains per second. */
	private static final float TRAIL_DELAY = 0.4f;
	private static final float TRAIL_SPEED = 0.8f;

	private float shownFor;
	private float alpha;
	private float trail = 1;
	private float trailDelay;

	/** Shows the bar for a while and holds the trail; call when the entity is hit. */
	public void reveal() {
		shownFor = SHOW_AFTER_HIT;
		trailDelay = TRAIL_DELAY;
	}

	public void update(float delta, boolean hovered, float fraction) {
		shownFor = Math.max(0, shownFor - delta);
		float target = hovered || shownFor > 0 ? 1 : 0;
		float step = delta / FADE;
		alpha = target > alpha ? Math.min(target, alpha + step) : Math.max(target, alpha - step);

		if (fraction >= trail) {
			trail = fraction;
		} else if (trailDelay > 0) {
			trailDelay = Math.max(0, trailDelay - delta);
		} else {
			trail = Math.max(fraction, trail - TRAIL_SPEED * delta);
		}
	}

	public float alpha() {
		return alpha;
	}

	/** The health fraction the trail still shows; at least the current fraction. */
	public float trail() {
		return trail;
	}
}
