package io.github.asdru22.fridium.systems.render.world;

/**
 * Something {@link RenderSystem} draws in the world, sorted by layer, then by depth, and drawing itself: a new kind of
 * world-drawn thing is a new class, not an edit to the system's drawing loop.
 */
interface WorldDrawable {
    int layer();

    float depth();

    /**
     * Draws it with {@code painter}, between the batch's begin and end.
     */
    void draw(WorldPainter painter);
}
