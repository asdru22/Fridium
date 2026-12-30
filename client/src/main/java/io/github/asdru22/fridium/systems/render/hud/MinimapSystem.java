package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.BlockColors;
import io.github.asdru22.fridium.render.MapMark;
import io.github.asdru22.fridium.render.MinimapLayout;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.function.BooleanSupplier;

/**
 * Client side: the minimap in the top-right corner of the window: the level from above ({@link MinimapTexture}) with a
 * dot for every living entity that has a {@link MapMarkComponent}. It turns with the view and follows whoever the camera
 * does, as {@link MinimapLayout} says. The mouse goes through it.
 */
public final class MinimapSystem implements GameSystem, Disposable {
    /**
     * Game pixels from the window's top-right corner to the map's frame.
     */
    private static final int MARGIN = 4;

    private final GamePixels canvas;
    private final Level level;
    private final IsoView view;
    private final BlockColors colors;
    private final BooleanSupplier visible;
    /**
     * Where the camera last followed someone, in tiles.
     */
    private final Vector2 middle;
    private final TextureRegion shown = new TextureRegion();
    /**
     * Made for the view's current quarter turn; null before the first frame.
     */
    private MinimapLayout layout;
    private MinimapTexture ground;
    /**
     * Whether a tile changed since {@link #ground} was made.
     */
    private boolean stale;

    /**
     * Draws only while {@code visible} says so, asked every frame.
     */
    public MinimapSystem(GamePixels canvas, Level level, IsoView view, BlockColors colors, BooleanSupplier visible) {
        this.canvas = canvas;
        this.level = level;
        this.view = view;
        this.colors = colors;
        this.visible = visible;
        middle = new Vector2((level.width() - 1) / 2f, (level.height() - 1) / 2f);
    }

    @Override
    public void update(World world, float delta) {
        // Followed while hidden too: with no one to follow, it shows where the last one was.
        world.firstWith(CameraTargetComponent.class, TransformComponent.class)
            .ifPresent(t -> middle.set(t.pos.x, t.pos.y));
        if (!visible.getAsBoolean()) return;
        refresh();

        int cell = layout.cell();
        int columns = layout.shownColumns(), rows = layout.shownRows();
        int firstColumn = layout.firstColumn(middle.x, middle.y), firstRow = layout.firstRow(middle.x, middle.y);
        int w = columns * cell, h = rows * cell;
        int x = canvas.width() - MARGIN - 1 - w, y = canvas.height() - MARGIN - 1 - h;

        var batch = canvas.kit().batch();
        canvas.kit().beginScreen();
        canvas.framed(x, y, w, h, Palette.PANEL, Palette.OUTLINE);
        // Texture rows go down, map rows up.
        shown.setRegion(firstColumn, layout.rows() - firstRow - rows, columns, rows);
        canvas.draw(shown, x, y, w, h);
        canvas.clipped(x, y, w, h, () -> {
            for (int layer = 0; layer <= MapMark.TOP; layer++) {
                int drawn = layer;
                world.eachEntity(MapMarkComponent.class, TransformComponent.class, (e, m, t) -> {
                    var mark = m.mark();
                    if (mark.layer() != drawn || e.hasComponent(DyingComponent.class)) return;
                    // A tile's center is half a tile past its left and lower edges.
                    float column = layout.column(t.pos.x, t.pos.y) + 0.5f - firstColumn;
                    float row = layout.row(t.pos.x, t.pos.y) + 0.5f - firstRow;
                    canvas.fill(mark.color(), x + (int) Math.floor(column * cell) - mark.size() / 2,
                        y + (int) Math.floor(row * cell) - mark.size() / 2, mark.size(), mark.size());
                });
            }
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * A tile of the level changed: the map is made anew when it is next drawn.
     */
    public void levelChanged() {
        stale = true;
    }

    /**
     * Makes the map anew if the view turned to another quarter or the level changed.
     */
    private void refresh() {
        if (!stale && layout != null && layout.quarters() == view.quarters()) return;
        stale = false;
        dispose();
        layout = new MinimapLayout(level.width(), level.height(), view.quarters());
        ground = new MinimapTexture(level, colors, layout);
        shown.setTexture(ground.texture());
    }

    @Override
    public void dispose() {
        if (ground != null) ground.dispose();
        ground = null;
    }
}
