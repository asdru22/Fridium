package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.IsoView;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Finds what a screen point shows in the creative mode's turned view: the frontmost block whose sprite covers the
 * point, and which of its three visible faces, or else the tile of the ground plane under it. Blocks are 16 pixels
 * wide and a block tall per {@link Iso#UNIT} pair, their cube at the bottom of the sprite, so a half block's top face
 * is lower.
 */
final class BlockPicker {
    /**
     * Sprite pixels from a block's left edge to its middle.
     */
    private static final float HALF_W = Iso.SPRITE_CENTER;
    /**
     * Pixels a block's sprite rises per block of height.
     */
    private static final float BLOCK_PX = 2 * Iso.UNIT;

    private final Vector2 view = new Vector2();
    private final Vector2 world = new Vector2();

    /**
     * What screen point (x, y), in game pixels, shows; null when it is off the canvas.
     */
    Hit pick(EditorMap map, IsoView rotation, float x, float y) {
        Hit best = null;
        float bestDepth = Float.NEGATIVE_INFINITY;
        for (int f = 0; f < map.width(); f++) {
            for (int g = 0; g < map.height(); g++) {
                var stack = map.stack(f, g);
                if (stack.isEmpty()) continue;
                rotation.toView(f, g, view);
                float h = 0;
                for (int i = 0; i < stack.size(); i++) {
                    float blockH = stack.get(i).block().height();
                    float px = x - Iso.screenX(view.x, view.y), py = y - Iso.screenY(view.x, view.y, h);
                    var face = stack.get(i).block().air() ? null : face(px, py, blockH);
                    float depth = Iso.depth(view.x, view.y, h);
                    if (face != null && depth > bestDepth) {
                        bestDepth = depth;
                        best = new Hit(f, g, i, face);
                    }
                    h += blockH;
                }
            }
        }
        if (best != null) return best;
        var ground = onPlane(map, rotation, x, y, 0);
        return ground == null ? null : new Hit(ground.f(), ground.g(), -1, Face.TOP);
    }

    /**
     * The top face of the tile whose top would be at height {@code h} under screen point (x, y), whatever stands in
     * front of it: for a stroke that paints one layer. The hit is on the tile's top block, or the ground for a hole;
     * null off the canvas.
     */
    Hit onPlane(EditorMap map, IsoView rotation, float x, float y, float h) {
        // The middle of a tile's top face is half a sprite right of and a unit above its sprite's corner.
        Iso.screenToWorld(x - HALF_W, y - Iso.UNIT, h, view);
        rotation.fromView(view.x, view.y, world);
        int f = Ground.tile(world.x), g = Ground.tile(world.y);
        return map.inside(f, g) ? new Hit(f, g, map.stack(f, g).size() - 1, Face.TOP) : null;
    }

    /**
     * The face of a block {@code blockH} tall that pixel (px, py) of its sprite is on, or null if it misses the cube.
     */
    private static Face face(float px, float py, float blockH) {
        if (px < 0 || px >= 2 * HALF_W) return null;
        float dx = Math.abs(px + 0.5f - HALF_W);
        float bottom = dx / 2, top = BLOCK_PX * blockH + BLOCK_PX - dx / 2;
        if (py < bottom || py >= top) return null;
        if (py >= BLOCK_PX * blockH + dx / 2) return Face.TOP;
        return px < HALF_W ? Face.LEFT : Face.RIGHT;
    }

    /**
     * A visible face of a block. Side faces face the view's -f (left on screen) and -g (right on screen).
     */
    enum Face {
        TOP(0, 0), LEFT(-1, 0), RIGHT(0, -1);

        /**
         * The view direction of the tile this face looks at.
         */
        final int df, dg;

        Face(int df, int dg) {
            this.df = df;
            this.dg = dg;
        }
    }

    /**
     * Block {@code index} of tile (f, g), bottom first, was hit on {@code face}; index -1 is the ground plane of a
     * tile with no blocks.
     */
    record Hit(int f, int g, int index, Face face) {
        boolean ground() {
            return index < 0;
        }

        /**
         * The tile next to this face, which a block placed against it goes on: the tile itself for a top face.
         */
        Vector2 against(IsoView rotation, Vector2 out) {
            rotation.dirFromView(face.df, face.dg, out);
            return out.set(f + Math.round(out.x), g + Math.round(out.y));
        }
    }
}
