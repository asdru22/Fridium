package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.systems.render.shader.DomeMesh;
import io.github.asdru22.fridium.systems.render.shader.DomeShader;
import io.github.asdru22.fridium.systems.render.shader.LandMask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns each {@link DomeIndicatorComponent} into two {@link DomeDraw}s for {@link RenderSystem}: its triangles are
 * projected through the {@link IsoView} and rasterized by the {@link DomeShader} into frame buffers one texel per game
 * pixel, so the dome keeps the world's pixel grid. Triangles wound clockwise on screen face away from the camera: they
 * make the far half, drawn darker and fainter behind whatever stands inside; the rest make the near half, drawn in
 * front of it. Both are cut off straight up from where the map ends, as {@link LandMask} has it. Frame buffers are kept for the next frames, one set per size. Call {@link #begin} once a frame, then
 * {@link #queue} before the batch begins: rasterizing binds other frame buffers and the viewport.
 */
final class DomeRaster implements Disposable {
    /**
     * Height of the dome's peak over its radius, in blocks per tile: a round dome's outline is a circle on screen when
     * its height is √1.5 times its radius, since a block is 8 pixels tall and a tile is about 11.3 pixels wide.
     */
    private static final float HEIGHT = 1.22f;
    /**
     * Empty game pixels kept around the dome in its frame buffer.
     */
    private static final int MARGIN = 2;
    /**
     * Brightness and opacity of the far half, the dome's inside seen through the near half.
     */
    private static final float BACK_SHADE = 0.7f, BACK_FADE = 0.6f;

    private final DomeShader shader = new DomeShader();
    private LandMask land;
    /**
     * Frame buffers by size, {@link Buffers#used} of each taken this frame.
     */
    private final Map<Long, Buffers> buffers = new HashMap<>();
    /**
     * Every corner's place on screen, relative to the frame buffer, two floats each.
     */
    private final float[] screen = new float[DomeMesh.TRIANGLES * 3 * 2];
    /**
     * Every corner's place in {@link #land}'s texture, two floats each.
     */
    private final float[] ground = new float[DomeMesh.TRIANGLES * 3 * 2];
    private final float[] front = new float[DomeMesh.TRIANGLES * 3 * DomeShader.FLOATS];
    private final float[] back = new float[DomeMesh.TRIANGLES * 3 * DomeShader.FLOATS];
    private final Vector3 world = new Vector3();
    private final Vector2 point = new Vector2();

    DomeRaster(Level level) {
        land = new LandMask(level);
    }

    /**
     * A tile of {@code level} changed, so there may be ground where there was none.
     */
    void levelChanged(Level level) {
        land.dispose();
        land = new LandMask(level);
    }

    /**
     * Starts a frame: every frame buffer may be drawn into again.
     */
    void begin() {
        for (var b : buffers.values()) b.used = 0;
    }

    /**
     * Rasterizes {@code dome}, standing on the floor at (f, g, h) seen through {@code view}, and adds its two halves to
     * {@code queue}.
     */
    void queue(DomeIndicatorComponent dome, float f, float g, float h, IsoView view, List<WorldDrawable> queue) {
        float r = dome.area.radius;
        if (r <= 0) return;
        // A circle of radius r on the floor reaches r * √2 tiles along each screen axis of the view.
        float halfWidth = r * (float) Math.sqrt(2) * 2 * Iso.UNIT;
        float below = r * (float) Math.sqrt(2) * Iso.UNIT;
        float above = (float) Math.hypot(below, r * HEIGHT * 2 * Iso.UNIT);
        int width = (int) Math.ceil(2 * halfWidth) + 2 * MARGIN;
        int height = (int) Math.ceil(below + above) + 2 * MARGIN;
        var anchor = view.toScreen(world.set(f, g, h), point);
        float x = anchor.x + Iso.SPRITE_CENTER - width / 2f;
        float y = anchor.y + Iso.FEET - below - MARGIN;

        var corners = DomeMesh.CORNERS;
        for (int c = 0, s = 0; c < corners.length; c += 3, s += 2) {
            world.set(f + corners[c] * r, g + corners[c + 1] * r, h + corners[c + 2] * r * HEIGHT);
            ground[s] = land.u(world.x);
            ground[s + 1] = land.v(world.y);
            var p = view.toScreen(world, point);
            screen[s] = p.x + Iso.SPRITE_CENTER - x;
            screen[s + 1] = p.y + Iso.FEET - y;
        }
        int frontCount = 0, backCount = 0;
        for (int t = 0; t < DomeMesh.TRIANGLES; t++) {
            int s = t * 6;
            float ax = screen[s], ay = screen[s + 1], bx = screen[s + 2], by = screen[s + 3];
            float cx = screen[s + 4], cy = screen[s + 5];
            boolean facing = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax) > 0;
            float middle = (corners[t * 9 + 2] + corners[t * 9 + 5] + corners[t * 9 + 8]) / 3;
            if (facing) frontCount = put(front, frontCount, s, middle);
            else backCount = put(back, backCount, s, middle);
        }

        float depth = view.depth(f, g, h);
        // Moving r tiles straight away from the camera takes r * √2 off depth.
        float reach = r * (float) Math.sqrt(2);
        float alpha = dome.area.opacity();
        var size = buffers.computeIfAbsent(key(width, height), k -> new Buffers(width, height));
        queue.add(new DomeDraw(raster(size, back, backCount, dome, BACK_SHADE, BACK_FADE), x, y, alpha, depth - reach));
        queue.add(new DomeDraw(raster(size, front, frontCount, dome, 1, 1), x, y, alpha, depth + reach));
    }

    /**
     * Writes triangle {@code s / 6}'s three corners into {@code into} after its first {@code count} corners, at height
     * {@code middle}; returns the new count.
     */
    private int put(float[] into, int count, int s, float middle) {
        for (int corner = 0; corner < 3; corner++) {
            int at = (count + corner) * DomeShader.FLOATS;
            into[at] = screen[s + corner * 2];
            into[at + 1] = screen[s + corner * 2 + 1];
            into[at + 2] = middle;
            into[at + 3] = corner == 0 ? 1 : 0;
            into[at + 4] = corner == 1 ? 1 : 0;
            into[at + 5] = ground[s + corner * 2];
            into[at + 6] = ground[s + corner * 2 + 1];
        }
        return count + 3;
    }

    /**
     * Rasterizes {@code count} corners of {@code corners} into a free frame buffer of {@code size}; returns its texture.
     */
    private Texture raster(Buffers size, float[] corners, int count, DomeIndicatorComponent dome, float shade,
                           float fade) {
        var buffer = size.take();
        buffer.begin();
        Gdx.gl.glClearColor(0, 0, 0, 0);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        shader.draw(corners, count, size.width, size.height, dome, land, shade, fade);
        buffer.end();
        return buffer.getColorBufferTexture();
    }

    private static long key(int width, int height) {
        return (long) width << 32 | height;
    }

    @Override
    public void dispose() {
        shader.dispose();
        land.dispose();
        for (var b : buffers.values()) b.all.forEach(FrameBuffer::dispose);
    }

    /**
     * Frame buffers of one size; the first {@link #used} are drawn into this frame and wait for the batch.
     */
    private static final class Buffers {
        final int width, height;
        final List<FrameBuffer> all = new ArrayList<>();
        int used;

        Buffers(int width, int height) {
            this.width = width;
            this.height = height;
        }

        FrameBuffer take() {
            if (used == all.size()) {
                var buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
                // One texel per game pixel, drawn crisp like the sprites.
                buffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                all.add(buffer);
            }
            return all.get(used++);
        }
    }
}
