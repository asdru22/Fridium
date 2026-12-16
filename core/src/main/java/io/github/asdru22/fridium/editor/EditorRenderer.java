package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.IsoView;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.entities.DecoOffsets;
import io.github.asdru22.fridium.entities.DecoSprites;
import io.github.asdru22.fridium.entities.TileSprites;
import io.github.asdru22.fridium.level.FloatShadows;
import io.github.asdru22.fridium.systems.render.FloatShadowMasks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws the map the creative mode edits through its {@link IsoView}: every block and decoration, every marker as a picture of
 * what appears there, back to front, and a faint diamond on each tile of the canvas with no block so its edges show.
 * The block under the cursor is lit, and what a click would put down is drawn faintly where it would go. Floating
 * blocks cast their {@link FloatShadows shadows} as in game.
 */
final class EditorRenderer implements Disposable {
    private static final Comparator<Draw> BACK_TO_FRONT = Comparator.comparingDouble(Draw::depth);
    /**
     * Opacity of what a click would put down.
     */
    private static final float GHOST_ALPHA = 0.55f;
    /**
     * Opacity of the light added to the block under the cursor.
     */
    private static final float LIT_ALPHA = 0.35f;
    private static final float HOLE_ALPHA = 0.18f;
    /**
     * Alpha kept by a marker seen from behind, which the game does not draw, so it can still be found and turned.
     */
    private static final float BEHIND_ALPHA = 0.35f;
    /**
     * Depth added to a marker, so it is drawn after the top block of its tile at the same spot.
     */
    private static final float MARKER_BIAS = 0.01f;
    /**
     * Depth added to a floating block's shadow, so it is drawn after the block it lies on.
     */
    private static final float SHADOW_BIAS = 0.01f;

    private final SpriteBatch batch;
    private final TileSprites tiles;
    private final DecoSprites decos;
    private final MarkerLooks looks;
    /**
     * Outline of a tile's top face, 16x8 pixels, for holes.
     */
    private final Texture diamond;
    private final FloatShadowMasks shadows = new FloatShadowMasks();
    private final List<Draw> queue = new ArrayList<>();
    private final Vector2 view = new Vector2();
    private final Vector2 offset = new Vector2();

    EditorRenderer(SpriteBatch batch, TileSprites tiles, DecoSprites decos, MarkerLooks looks) {
        this.batch = batch;
        this.tiles = tiles;
        this.decos = decos;
        this.looks = looks;
        diamond = diamond();
    }

    private static Texture diamond() {
        int w = (int) (2 * Iso.SPRITE_CENTER), h = (int) (2 * Iso.UNIT);
        var pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        for (int x = 0; x < w; x++) {
            int edge = (int) (Math.abs(x + 0.5f - w / 2f) / 2);
            // Pixmap rows count down from the top.
            pixmap.drawPixel(x, edge);
            pixmap.drawPixel(x, h - 1 - edge);
        }
        var texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    /**
     * Draws {@code map} through {@code viewport}'s camera, {@code scale} window pixels per game pixel; {@code hover}
     * is lit and {@code ghost} drawn faintly, each if not null.
     */
    void draw(EditorMap map, IsoView rotation, Viewport viewport, float scale, BlockPicker.Hit hover, Tool.Ghost ghost) {
        queue.clear();
        for (int f = 0; f < map.width(); f++) {
            for (int g = 0; g < map.height(); g++) {
                rotation.toView(f, g, view);
                var stack = map.stack(f, g);
                // A floating stack shows the hole under it too.
                if (stack.isEmpty() || stack.getFirst().air())
                    queue.add(new Draw(null, view.x, view.y, 0, Iso.depth(view.x, view.y, -1), HOLE_ALPHA, false));
                if (stack.isEmpty()) continue;
                float h = 0;
                for (int i = 0; i < stack.size(); i++) {
                    if (stack.get(i).air()) {
                        h += stack.get(i).height();
                        continue;
                    }
                    boolean lit = hover != null && hover.f() == f && hover.g() == g && hover.index() == i;
                    var look = Blocks.inView(stack.get(i), rotation.quarters());
                    queue.add(new Draw(tiles.sprite(look), view.x, view.y, h, Iso.depth(view.x, view.y, h), 1, lit));
                    h += stack.get(i).height();
                }
                var deco = map.deco(f, g);
                // Drawn as a block on top of the stack would be: its sprite stands on the tile's top, a little off
                // its center as in game.
                if (deco != null) {
                    DecoOffsets.of(f, g, offset);
                    rotation.toView(f + offset.x, g + offset.y, view);
                    queue.add(new Draw(decos.sprite(deco), view.x, view.y, h, Iso.depth(view.x, view.y, h), 1, false));
                }
            }
        }
        var floating = FloatShadows.of(map.width(), map.height(), map::stack);
        for (var s : floating.all()) {
            rotation.toView(s.f(), s.g(), view);
            var mask = new TextureRegion(shadows.mask(floating, s, rotation));
            // Just after the block it lies on, before anything above it.
            queue.add(new Draw(mask, view.x, view.y, s.surface(),
                Iso.depth(view.x, view.y, s.surface() - 1) + SHADOW_BIAS, shadows.alpha(s), false, true));
        }
        for (var m : map.markers()) {
            rotation.toView(m.f(), m.g(), view);
            float top = map.top(m.f(), m.g());
            var facing = looks.facing(m.kind(), m.turn());
            var inView = facing == null ? null : rotation.facing(facing);
            queue.add(actor(looks.of(m.kind(), map, m.ref(), inView), view.x, view.y, top, 1, inView));
        }
        if (ghost != null) {
            rotation.toView(ghost.f(), ghost.g(), view);
            queue.add(ghost.block()
                ? new Draw(ghost.region(), view.x, view.y, ghost.h(), Iso.depth(view.x, view.y, ghost.h()), GHOST_ALPHA, false)
                : actor(ghost.region(), view.x, view.y, ghost.h(), GHOST_ALPHA, ghost.facing()));
        }
        queue.sort(BACK_TO_FRONT);

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        for (var d : queue) draw(d, scale);
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * A marker's picture, faint when {@code facing} (in the view; null for one that looks the same from everywhere)
     * looks away, as the game hides it behind its wall.
     */
    private static Draw actor(TextureRegion region, float f, float g, float h, float alpha, Direction facing) {
        if (facing != null && facing.back) alpha *= BEHIND_ALPHA;
        return new Draw(region, f, g, h, Iso.depth(f, g, h) + MARKER_BIAS, alpha, false);
    }

    private void draw(Draw d, float scale) {
        float x = Iso.screenX(d.f, d.g), y = Iso.screenY(d.f, d.g, d.h);
        if (d.shade) {
            batch.setColor(0, 0, 0, d.alpha);
            batch.draw(d.region, Iso.snap(x, scale), Iso.snap(y, scale));
            return;
        }
        batch.setColor(1, 1, 1, d.alpha);
        if (d.region == null) {
            batch.draw(diamond, Iso.snap(x, scale), Iso.snap(y, scale));
            return;
        }
        // Pictures narrower than a block, such as item icons, stand centered on the tile.
        float left = Iso.snap(x + Iso.SPRITE_CENTER - d.region.getRegionWidth() / 2f, scale);
        float bottom = Iso.snap(d.region.getRegionWidth() < 2 * Iso.SPRITE_CENTER ? y + Iso.FEET : y, scale);
        batch.draw(d.region, left, bottom);
        if (d.lit) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1, 1, 1, LIT_ALPHA);
            batch.draw(d.region, left, bottom);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    @Override
    public void dispose() {
        diamond.dispose();
        shadows.dispose();
    }

    /**
     * {@code region} with its bottom-left corner at the view's (f, g, h); a null region is a hole's diamond.
     */
    private record Draw(TextureRegion region, float f, float g, float h, float depth, float alpha, boolean lit,
                        boolean shade) {
        Draw(TextureRegion region, float f, float g, float h, float depth, float alpha, boolean lit) {
            this(region, f, g, h, depth, alpha, lit, false);
        }
    }
}
