package io.github.asdru22.fridium.systems.render.window;

/**
 * How far something larger than its view has been moved, by dragging it or scrolling, in game pixels, y up. A press
 * that never moves {@link #SLACK} pixels is a click, told on release, so dragging does not click what it started on.
 */
final class Pan {
    static final int SLACK = 3;

    private float x, y;
    private float lastX, lastY;
    private boolean held, dragging;

    float x() {
        return x;
    }

    float y() {
        return y;
    }

    /**
     * Follows the mouse for one frame. {@code pressed}: the button went down inside the view this frame; {@code down}:
     * it is still held. Returns whether a press ended as a click.
     */
    boolean drag(float mouseX, float mouseY, boolean pressed, boolean down) {
        if (pressed) {
            held = true;
            dragging = false;
            lastX = mouseX;
            lastY = mouseY;
        }
        if (!held) return false;
        float dx = mouseX - lastX, dy = mouseY - lastY;
        if (dragging || Math.abs(dx) >= SLACK || Math.abs(dy) >= SLACK) {
            dragging = true;
            x += dx;
            y += dy;
            lastX = mouseX;
            lastY = mouseY;
        }
        if (down) return false;
        held = false;
        return !dragging;
    }

    void scroll(float pixels) {
        y += pixels;
    }

    void clamp(float minX, float maxX, float minY, float maxY) {
        x = Math.clamp(x, minX, maxX);
        y = Math.clamp(y, minY, maxY);
    }

    /**
     * Forgets a press still held, keeping where things are.
     */
    void release() {
        held = false;
    }
}
