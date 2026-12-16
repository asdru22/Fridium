package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * No bar at all.
 */
public final class Hidden implements AttackBarLook {
    @Override
    public void draw(PixelKit kit, Frame frame, float readiness) {
    }
}
