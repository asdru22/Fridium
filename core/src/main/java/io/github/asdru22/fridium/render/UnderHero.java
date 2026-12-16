package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * Centred under the own hero's feet.
 */
public final class UnderHero implements AttackBarLook {
    /**
     * Game pixels from the feet down to the bottom of the bar's inside.
     */
    private static final int DROP = 3;

    @Override
    public void draw(PixelKit kit, Frame frame, float readiness) {
        var feet = frame.heroFeet();
        if (feet == null) return;
        int size = frame.size();
        AttackBarLook.bar(kit, Math.round(feet.x - WIDTH * size / 2f), Math.round(feet.y) - DROP * size, size, readiness);
    }
}
