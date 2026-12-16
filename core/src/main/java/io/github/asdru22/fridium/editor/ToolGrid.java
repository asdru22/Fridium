package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * A column of every {@link Tool} in the palette, grouped under its {@link Tool#group heading}, along the right edge
 * of the window so it can stay open while building. It lists the session's tools as they are, so a block, decoration
 * or other thing registered in content shows up here with no change. Opened and closed with I; the wheel scrolls it
 * when it is taller than the room it has. Sizes are in font pixels unless named otherwise.
 */
final class ToolGrid {
    private static final Color BUTTON = new Color(0.22f, 0.23f, 0.32f, 1f);
    private static final Color HOVER = new Color(0.36f, 0.37f, 0.5f, 1f);
    private static final int COLUMNS = 4;
    private static final int SLOT = 20;
    private static final int GAP = 2;
    private static final int MARGIN = 5;
    private static final int LINE = PixelFont.HEIGHT + 4;
    /**
     * Window pixels the wheel scrolls per notch, in font pixels.
     */
    private static final int SCROLL_STEP = SLOT + GAP;
    /**
     * The panel's width, the same as the spawn pool panel above it.
     */
    static final int WIDTH = COLUMNS * SLOT + (COLUMNS - 1) * GAP + 2 * MARGIN;

    private final PixelKit kit;
    private final List<Slot> slots = new ArrayList<>();
    private boolean open;
    /**
     * Window pixels the content is scrolled up by.
     */
    private float scroll;
    private Rectangle area;

    ToolGrid(PixelKit kit) {
        this.kit = kit;
    }

    void toggle() {
        open = !open;
    }

    /**
     * Draws the grid, if open, in the window rectangle from {@code left} to {@code right} and {@code bottom} to
     * {@code top}, in window pixels; (mouseX, mouseY) is the cursor, y up. Adds the panel to {@code panels}.
     */
    void draw(EditorSession session, int size, int left, int bottom, int top, float mouseX, float mouseY,
              List<Rectangle> panels) {
        slots.clear();
        area = null;
        if (!open || top - bottom < (SLOT + 2 * MARGIN + 2 * LINE) * size) return;
        int width = WIDTH * size;
        area = new Rectangle(left, bottom, width, top - bottom);
        panels.add(area);
        kit.rect(Palette.PANEL, 1, left, bottom, width, top - bottom);

        // The hovered tool's name sits in a footer; the list scrolls in the room above it.
        int footer = bottom + MARGIN * size + PixelFont.HEIGHT * size;
        int viewTop = top - MARGIN * size, viewBottom = footer + 2 * size;
        var groups = groups(session.tools);
        int content = 0;
        for (var tools : groups.values()) content += LINE * size + rows(tools.size()) * (SLOT + GAP) * size;
        scroll = MathUtils.clamp(scroll, 0, Math.max(0, content - (viewTop - viewBottom)));

        int y = viewTop + Math.round(scroll);
        String hovered = null;
        for (var entry : groups.entrySet()) {
            y -= LINE * size;
            int baseline = y + (LINE - PixelFont.HEIGHT) * size / 2;
            if (y >= viewBottom && y + LINE * size <= viewTop)
                text(Text.get(entry.getKey()), Palette.GOLD, left + MARGIN * size, baseline, size);
            var tools = entry.getValue();
            for (int i = 0; i < tools.size(); i++) {
                int column = i % COLUMNS, row = i / COLUMNS;
                int sx = left + (MARGIN + column * (SLOT + GAP)) * size;
                int sy = y - (row + 1) * (SLOT + GAP) * size + GAP * size;
                if (sy < viewBottom || sy + SLOT * size > viewTop) continue;
                var tool = tools.get(i);
                var rect = new Rectangle(sx, sy, SLOT * size, SLOT * size);
                boolean over = rect.contains(mouseX, mouseY);
                if (over) hovered = tool.name();
                slot(session, tool, rect, over, size);
            }
            y -= rows(tools.size()) * (SLOT + GAP) * size;
        }
        text(hovered != null ? hovered : session.tool().name(), hovered != null ? Color.WHITE : Palette.GOLD,
            left + MARGIN * size, bottom + MARGIN * size, size);
    }

    /**
     * Picks the tool at window point (x, y), y up; false if there is none.
     */
    boolean click(EditorSession session, float x, float y) {
        for (var s : slots) {
            if (s.area.contains(x, y)) {
                session.select(s.index);
                return true;
            }
        }
        return false;
    }

    /**
     * Scrolls by {@code notches} of the wheel, down positive, if window point (x, y) is on the grid; false otherwise.
     */
    boolean scroll(float x, float y, float notches, int size) {
        if (area == null || !area.contains(x, y)) return false;
        scroll += notches * SCROLL_STEP * size;
        return true;
    }

    private void slot(EditorSession session, Tool tool, Rectangle rect, boolean over, int size) {
        int index = session.tools.indexOf(tool);
        boolean chosen = index == session.selected();
        kit.rect(chosen ? Palette.GOLD : Palette.OUTLINE, 1, rect.x, rect.y, rect.width, rect.height);
        kit.rect(over ? HOVER : BUTTON, 1, rect.x + size, rect.y + size, rect.width - 2 * size, rect.height - 2 * size);
        var icon = tool.icon(session.map, session.chosen());
        if (icon != null) {
            float iw = icon.getRegionWidth() * size, ih = icon.getRegionHeight() * size;
            kit.batch().setColor(Color.WHITE);
            kit.batch().draw(icon, rect.x + (rect.width - iw) / 2f, rect.y + (rect.height - ih) / 2f, iw, ih);
        }
        slots.add(new Slot(rect, index));
    }

    /**
     * The tools under each heading, headings in the order their first tool comes in the palette.
     */
    private static LinkedHashMap<Txt, List<Tool>> groups(List<Tool> tools) {
        var groups = new LinkedHashMap<Txt, List<Tool>>();
        for (var tool : tools) groups.computeIfAbsent(tool.group(), g -> new ArrayList<>()).add(tool);
        return groups;
    }

    private static int rows(int count) {
        return (count + COLUMNS - 1) / COLUMNS;
    }

    private void text(String text, Color color, float x, float y, int size) {
        kit.text(text, x, y, size, color, 1);
    }

    private record Slot(Rectangle area, int index) {
    }
}
