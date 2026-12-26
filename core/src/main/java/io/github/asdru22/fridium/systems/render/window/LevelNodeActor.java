package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.render.LevelNode;
import io.github.asdru22.fridium.render.LevelRoad;
import io.github.asdru22.fridium.render.LevelRoad.State;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.function.Supplier;

/**
 * Client side: one level's node on the road of the {@link LevelTab}, its number in it, and the line down to the next
 * one, filled as far as the hero's XP goes. The next node is an actor of the same size right below. Sizes are in font
 * pixels.
 */
final class LevelNodeActor extends Widget {
    /**
     * The room of one node, and from one node's middle to the next's.
     */
    static final int WIDTH = LevelNode.LARGEST, HEIGHT = 26;
    private static final int LINE_WIDTH = 3;

    private final PixelKit kit;
    private final Supplier<LevelRoad> road;
    private final int level;
    private final LevelNode node;

    LevelNodeActor(PixelKit kit, Supplier<LevelRoad> road, int level) {
        this.kit = kit;
        this.road = road;
        this.level = level;
        node = LevelNode.of(level);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        var now = road.get();
        int x = (int) getX(), y = (int) getY();
        if (level < LevelCurve.MAX_LEVEL) drawLine(now.walked(level), x, y, parentAlpha);

        var state = now.state(level);
        int left = x + (WIDTH - node.size) / 2, bottom = y + bottom(node);
        drawShape(state == State.AHEAD ? node.far : node.near, left, bottom, node.size, parentAlpha);
        if (state != State.REACHED) drawShape(Palette.BAR_BACK, left + 1, bottom + 1, node.size - 2, parentAlpha);

        var number = Integer.toString(level);
        int textX = x + (WIDTH - kit.font().width(number)) / 2, baseline = bottom + (node.size - PixelFont.HEIGHT) / 2;
        // Dark on a filled node, where white would be hard to read.
        if (state == State.REACHED)
            kit.text(number, textX, baseline, 1, Palette.BLACK_TEXT, Palette.WHITE_SHADOW, parentAlpha);
        else kit.text(number, textX, baseline, 1, state.text, parentAlpha);
    }

    /**
     * From this node's lower edge to the next one's upper edge, {@code walked} of it filled from the top.
     */
    private void drawLine(float walked, int x, int y, float alpha) {
        var next = LevelNode.of(level + 1);
        int top = y + bottom(node), end = y - HEIGHT + bottom(next) + next.size;
        int length = top - end, filled = Math.round(length * walked), left = x + (WIDTH - LINE_WIDTH) / 2;
        kit.rect(Palette.LOCKED, alpha, left, end, LINE_WIDTH, length - filled);
        kit.rect(Palette.XP_FILL, alpha, left, top - filled, LINE_WIDTH, filled);
    }

    private void drawShape(Color color, int x, int y, int size, float alpha) {
        for (int row = 0; row < size; row++) {
            int width = node.width(row, size);
            kit.rect(color, alpha, x + (size - width) / 2, y + row, width, 1);
        }
    }

    /**
     * From an actor's bottom edge to its node's, which puts the middles of all nodes at one height.
     */
    private static int bottom(LevelNode node) {
        return (HEIGHT - node.size) / 2;
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }

    @Override
    public float getPrefHeight() {
        return HEIGHT;
    }
}
