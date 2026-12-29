package io.github.asdru22.fridium.render;


/**
 * Under the cursor; not under the grab cursor, which does not attack.
 */
public final class OnCursor implements AttackBarLook {
    @Override
    public void draw(PixelKit kit, Frame frame, float readiness) {
        if (!frame.grabbing()) AttackBarLook.bar(kit, frame.cursorX(), frame.cursorY(), frame.size(), readiness);
    }
}
