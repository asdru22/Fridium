package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * The flat white textures {@link RenderSystem} lays on the ground, tinted when drawn: shadow ellipses and area
 * indicator rings, filled or outlines, each twice as wide as tall. Made on demand, one per width in game pixels, and
 * kept.
 */
final class GroundTextures implements Disposable {
    private final Map<Integer, Texture> rings = new HashMap<>();
    private final Map<Integer, Texture> outlines = new HashMap<>();
    private final Map<Integer, Texture> ellipses = new HashMap<>();

    /**
     * A white pixel-art ellipse ring {@code width} pixels wide and half as tall: a solid 1-pixel outline around a faint
     * fill, tinted when drawn.
     */
    private static Texture makeRing(int width) {
        return maskTexture(width, GroundTextures::ringAlpha);
    }

    /**
     * A white pixel-art ellipse outline {@code width} pixels wide and half as tall, empty inside, tinted when drawn.
     */
    private static Texture makeOutline(int width) {
        return maskTexture(width, GroundTextures::outlineAlpha);
    }

    /**
     * A white pixel-art ellipse {@code width} pixels wide and half as tall, tinted when drawn.
     */
    private static Texture makeEllipse(int width) {
        return maskTexture(width, GroundTextures::ellipseAlpha);
    }

    /**
     * A white texture {@code width} pixels wide and half as tall, each pixel as opaque as {@code mask} says.
     */
    private static Texture maskTexture(int width, PixelMask mask) {
        int height = Math.max(1, Math.round(width / 2f));
        var pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        float rx = width / 2f, ry = height / 2f;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                float alpha = mask.alpha(x, y, rx, ry);
                if (alpha <= 0) continue;
                pixmap.setColor(1, 1, 1, alpha);
                pixmap.drawPixel(x, y);
            }
        }
        var texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    /**
     * Opacity of pixel (x, y) of a ring with radii rx and ry: a solid outline around a faint fill, 0 outside.
     */
    static float ringAlpha(int x, int y, float rx, float ry) {
        if (!inEllipse(x, y, rx, ry)) return 0;
        return onEdge(x, y, rx, ry) ? 1f : 0.22f;
    }

    /**
     * Opacity of pixel (x, y) of an outline with radii rx and ry: 1 on the edge, 0 elsewhere.
     */
    static float outlineAlpha(int x, int y, float rx, float ry) {
        return inEllipse(x, y, rx, ry) && onEdge(x, y, rx, ry) ? 1 : 0;
    }

    /**
     * The mask of a ring: {@link #ringAlpha} when filled, {@link #outlineAlpha} when not.
     */
    static PixelMask ringMask(boolean fill) {
        return fill ? GroundTextures::ringAlpha : GroundTextures::outlineAlpha;
    }

    /**
     * Whether pixel (x, y), inside the ellipse, has a 4-neighbour outside it.
     */
    private static boolean onEdge(int x, int y, float rx, float ry) {
        return !inEllipse(x - 1, y, rx, ry) || !inEllipse(x + 1, y, rx, ry)
            || !inEllipse(x, y - 1, rx, ry) || !inEllipse(x, y + 1, rx, ry);
    }

    /**
     * Opacity of pixel (x, y) of a solid ellipse with radii rx and ry: 1 inside, 0 outside.
     */
    static float ellipseAlpha(int x, int y, float rx, float ry) {
        return inEllipse(x, y, rx, ry) ? 1 : 0;
    }

    private static boolean inEllipse(int x, int y, float rx, float ry) {
        float dx = (x + 0.5f - rx) / rx, dy = (y + 0.5f - ry) / ry;
        return dx * dx + dy * dy <= 1;
    }

    /**
     * A ring {@code width} pixels wide, filled or an outline alone: see {@link #ringMask}.
     */
    Texture ring(int width, boolean fill) {
        return fill ? rings.computeIfAbsent(width, GroundTextures::makeRing)
            : outlines.computeIfAbsent(width, GroundTextures::makeOutline);
    }

    /**
     * A solid ellipse {@code width} pixels wide.
     */
    Texture ellipse(int width) {
        return ellipses.computeIfAbsent(width, GroundTextures::makeEllipse);
    }

    @Override
    public void dispose() {
        ellipses.values().forEach(Texture::dispose);
        ellipses.clear();
        rings.values().forEach(Texture::dispose);
        rings.clear();
        outlines.values().forEach(Texture::dispose);
        outlines.clear();
    }

    /**
     * Opacity of pixel (x, y) of a flat texture with radii rx and ry, 0 for none.
     */
    interface PixelMask {
        float alpha(int x, int y, float rx, float ry);
    }
}
