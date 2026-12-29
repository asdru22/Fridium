package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.level.FloatShadows;

import java.util.HashMap;
import java.util.Map;

/**
 * How a {@link FloatShadows.Shadow} looks: a dark square on its tile's top, seen as a 16x8 diamond, smaller and fainter
 * the higher the block casting it floats. Its edges are pulled in from the tile's, except toward a neighbour with a
 * shadow at the same height: there it reaches the edge, so the shadows of blocks floating side by side join into one
 * shape, pulled in only along its outline. Drawn white, to tint black; its bottom-left corner goes where a block's
 * sprite would at the tile's top. Textures are made on demand, one per inset and set of joined neighbours, and kept.
 */
public final class FloatShadowMasks implements Disposable {
    /**
     * Opacity of the shadow of a block floating right over its surface.
     */
    private static final float ALPHA = 0.4f;
    /**
     * Blocks of gap at which a shadow reaches its smallest and faintest.
     */
    private static final float FADE_GAP = 5;
    private static final float MIN_SCALE = 0.4f;
    /**
     * Insets are rounded to this many steps per tile, to share textures.
     */
    private static final int STEPS = 32;
    private static final int WIDTH = (int) (2 * Iso.SPRITE_CENTER), HEIGHT = (int) (2 * Iso.UNIT);
    /**
     * Neighbour directions in the view, sides first, then corners; bit i of a join set is direction i.
     */
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final Map<Integer, Texture> textures = new HashMap<>();
    private final Vector2 dir = new Vector2();

    /**
     * How much of a tile across the shadow of a block {@code gap} blocks over its surface covers, 1 for all of it.
     */
    private static float scale(float gap) {
        return Math.max(MIN_SCALE, 1 - gap / FADE_GAP);
    }

    public float alpha(FloatShadows.Shadow shadow) {
        return ALPHA * scale(shadow.gap());
    }

    /**
     * The picture of {@code shadow}, one of {@code all}, as {@code view} shows it.
     */
    public Texture mask(FloatShadows all, FloatShadows.Shadow shadow, IsoView view) {
        int joins = 0;
        for (int i = 0; i < DIRS.length; i++) {
            view.dirFromView(DIRS[i][0], DIRS[i][1], dir);
            int nf = shadow.f() + Math.round(dir.x), ng = shadow.g() + Math.round(dir.y);
            if (all.has(nf, ng, shadow.surface())) joins |= 1 << i;
        }
        int inset = Math.round((1 - scale(shadow.gap())) / 2 * STEPS);
        int key = inset << DIRS.length | joins;
        return textures.computeIfAbsent(key, k -> make(inset / (float) STEPS, k & ((1 << DIRS.length) - 1)));
    }

    private static Texture make(float inset, int joins) {
        var pixmap = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(1, 1, 1, 1);
        var at = new Vector2();
        for (int x = 0; x < WIDTH; x++) {
            for (int row = 0; row < HEIGHT; row++) {
                // Pixmap rows count down from the top; (u, v) is the pixel's spot on the tile in view tiles from its
                // middle. Pixel centers never fall on a tile edge, so each screen pixel belongs to one tile.
                Iso.screenToWorldDir(x + 0.5f - WIDTH / 2f, HEIGHT - row - 0.5f - HEIGHT / 2f, at);
                if (covers(at.x, at.y, inset, joins)) pixmap.drawPixel(x, row);
            }
        }
        var texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    /**
     * Whether point (u, v) of the tile is in the shadow: the tile less {@code inset} along each edge without a joined
     * neighbour, and less the corner square toward a missing diagonal neighbour where both sides beside it join.
     */
    private static boolean covers(float u, float v, float inset, int joins) {
        if (u < -0.5f || u >= 0.5f || v < -0.5f || v >= 0.5f) return false;
        float edge = 0.5f - inset;
        if (u >= edge && !joined(joins, 0) || u < -edge && !joined(joins, 1)) return false;
        if (v >= edge && !joined(joins, 2) || v < -edge && !joined(joins, 3)) return false;
        for (int i = 4; i < DIRS.length; i++) {
            if (joined(joins, i)) continue;
            if (u * DIRS[i][0] >= edge && v * DIRS[i][1] >= edge) return false;
        }
        return true;
    }

    private static boolean joined(int joins, int dir) {
        return (joins & 1 << dir) != 0;
    }

    @Override
    public void dispose() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
