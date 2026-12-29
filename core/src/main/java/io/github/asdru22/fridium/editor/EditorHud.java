package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.render.Palette;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * The creative mode's overlay, in window pixels: help and what is under the cursor at the top left, the palette of
 * {@link Tool tools} along the bottom, the door and spawn pool panel at the top right, the last message, and the prompt for
 * the name to save as, and the {@link ToolGrid} under the pools when open. Its buttons act on the {@link EditorSession}; they are laid out again every frame, so
 * {@link #click} and {@link #covers} use where they were last drawn.
 */
final class EditorHud {
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    private static final Color BUTTON = new Color(0.22f, 0.23f, 0.32f, 1f);
    /**
     * Font pixels between lines, cap height included.
     */
    private static final int LINE = PixelFont.LINE;
    /**
     * Size of one palette slot in font pixels.
     */
    private static final int SLOT = 20;
    /**
     * The refs chosen from a fixed list of names, each with its heading in the panel.
     */
    private static final List<Named> NAMED = List.of(new Named(MarkerKind.Ref.EXIT, Txt.EDITOR_DOOR_TO),
        new Named(MarkerKind.Ref.TABLE, Txt.EDITOR_CHEST_LOOT), new Named(MarkerKind.Ref.ITEM, Txt.EDITOR_ITEM),
        new Named(MarkerKind.Ref.NPC, Txt.EDITOR_NPC));

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final PixelFont font;
    private final List<Button> buttons = new ArrayList<>();
    private final List<Rectangle> panels = new ArrayList<>();
    private final ToolGrid grid;
    /**
     * Right edge of the palette at the last {@link #draw}, in window pixels.
     */
    private int paletteRight;
    /**
     * Window pixels per font pixel at the last {@link #draw}.
     */
    private int size = 1;

    EditorHud(PixelKit kit) {
        this.kit = kit;
        this.grid = new ToolGrid(kit);
        this.batch = kit.batch();
        this.font = kit.font();
    }

    /**
     * Draws the overlay with font pixels {@code size} window pixels wide. {@code hover} is the tile under the cursor,
     * or null; {@code prompt} the name being typed to save as, or null when not saving.
     */
    void draw(EditorSession session, BlockPicker.Hit hover, String prompt, int size) {
        this.size = size;
        buttons.clear();
        panels.clear();
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        kit.beginScreen();
        info(session, hover, size, h);
        int paletteTop = palette(session, size, w);
        int poolsBottom = pools(session, size, w, h);
        int gridLeft = w - ToolGrid.WIDTH * size - 3 * size;
        int gridBottom = paletteRight > gridLeft ? paletteTop + size : 3 * size;
        grid.draw(session, size, gridLeft, gridBottom, poolsBottom - 2 * size, Gdx.input.getX(),
            h - 1 - Gdx.input.getY(), panels);
        var message = session.message();
        if (message != null) centered(message, Palette.GOLD, w, paletteTop + 2 * size + LINE * size, size);
        if (prompt != null) prompt(prompt, size, w, h);
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Runs the button at window point (x, y), y up; false if there is none.
     */
    boolean click(EditorSession session, float x, float y) {
        if (grid.click(session, x, y)) return true;
        for (var b : buttons) {
            if (b.area.contains(x, y)) {
                b.action.run();
                return true;
            }
        }
        return false;
    }

    void toggleGrid() {
        grid.toggle();
    }

    /**
     * Scrolls the tool grid by {@code notches} if window point (x, y), y up, is on it; false otherwise.
     */
    boolean scroll(float x, float y, float notches) {
        return grid.scroll(x, y, notches, size);
    }

    /**
     * Whether window point (x, y), y up, is on the overlay, so the map under it is not clicked.
     */
    boolean covers(float x, float y) {
        for (var p : panels) if (p.contains(x, y)) return true;
        return false;
    }

    private static String[] help() {
        return new String[]{Text.get(Txt.EDITOR_HELP_PLACE), Text.get(Txt.EDITOR_HELP_TOOLS), Text.get(Txt.EDITOR_HELP_GRID)};
    }

    private void info(EditorSession session, BlockPicker.Hit hover, int size, int h) {
        int x = 3 * size, y = h - 3 * size - PixelFont.HEIGHT * size;
        var name = session.name() == null ? Text.get(Txt.CREATIVE_NEW_MAP) : session.name();
        var title = Text.get(session.dirty() ? Txt.EDITOR_TITLE_UNSAVED : Txt.EDITOR_TITLE, name);
        text(title, Palette.GOLD, x, y, size);
        y -= LINE * size;
        text(Text.get(Txt.EDITOR_TOOL, session.tool().name()), Color.WHITE, x, y, size);
        y -= LINE * size;
        if (hover != null) {
            var stack = session.map.stack(hover.f(), hover.g());
            var marker = session.map.marker(hover.f(), hover.g());
            var tile = Text.get(Txt.EDITOR_TILE, String.valueOf(hover.f()), String.valueOf(hover.g()),
                format(session.map.top(hover.f(), hover.g())))
                + (stack.isEmpty() ? "  " + Text.get(Txt.EDITOR_HOLE) : "  " + stack.getLast().id())
                + (marker == null ? "" : "  " + marker.kind().id + (marker.ref() == null ? "" : " " + marker.ref()));
            text(tile, Color.WHITE, x, y, size);
        }
        y -= LINE * size * 3 / 2;
        for (var line : help()) {
            text(line, DIM, x, y, size);
            y -= LINE * size;
        }
    }

    /**
     * Draws the palette centered along the bottom and returns its top edge.
     */
    private int palette(EditorSession session, int size, int w) {
        var tools = session.tools;
        int slot = SLOT * size, gap = 2 * size;
        int total = tools.size() * slot + (tools.size() - 1) * gap;
        int x = (w - total) / 2, y = 3 * size;
        paletteRight = x + total + gap;
        panels.add(new Rectangle(x - gap, y - gap, total + 2 * gap, slot + 2 * gap));
        kit.rect(Palette.PANEL, 1, x - gap, y - gap, total + 2 * gap, slot + 2 * gap);
        for (int i = 0; i < tools.size(); i++) {
            int sx = x + i * (slot + gap);
            boolean chosen = i == session.selected();
            kit.rect(chosen ? Palette.GOLD : Palette.OUTLINE, 1, sx, y, slot, slot);
            kit.rect(BUTTON, 1, sx + size, y + size, slot - 2 * size, slot - 2 * size);
            var icon = tools.get(i).icon(session.map, session.chosen());
            if (icon != null) {
                int iw = icon.getRegionWidth() * size, ih = icon.getRegionHeight() * size;
                batch.setColor(Color.WHITE);
                batch.draw(icon, sx + (slot - iw) / 2f, y + (slot - ih) / 2f, iw, ih);
            }
            if (i < 9) text(String.valueOf(i + 1), Color.WHITE, sx + 2 * size, y + slot - PixelFont.HEIGHT * size - 2 * size, size);
            int index = i;
            buttons.add(new Button(new Rectangle(sx, y, slot, slot), () -> session.select(index)));
        }
        return y + slot + gap;
    }

    /**
     * Draws the panel at the top right, where the map may go in a run and what doors, chests and items name above the
     * spawn pools, and returns its bottom edge.
     */
    private int pools(EditorSession session, int size, int w, int h) {
        var enemies = List.copyOf(Enemies.all());
        int width = 96 * size, line = LINE * size;
        var placement = session.map.placement();
        int height = (14 + (placement == null ? 0 : 3) + enemies.size()) * line + 4 * size;
        int left = w - width - 3 * size, top = h - 3 * size;
        panels.add(new Rectangle(left, top - height, width, height));
        kit.rect(Palette.PANEL, 1, left, top - height, width, height);
        int x = left + 3 * size, y = top - 3 * size - PixelFont.HEIGHT * size;
        text(Text.get(Txt.EDITOR_ROOM), Palette.GOLD, x, y, size);
        y -= line;
        int arrow = left + width - 10 * size;
        choice(null, placement == null ? Text.get(Txt.EDITOR_NONE) : placement.slot().id, x, arrow, y, size,
            session::cycleSlot);
        y -= line;
        if (placement != null) {
            choice(Txt.EDITOR_ROOM_FROM, Integer.toString(placement.from()), x, arrow, y, size, session::cycleFrom);
            y -= line;
            var to = placement.to() == RoomPlacement.NO_LIMIT ? Text.get(Txt.EDITOR_NONE)
                : Integer.toString(placement.to());
            choice(Txt.EDITOR_ROOM_TO, to, x, arrow, y, size, session::cycleTo);
            y -= line;
            choice(Txt.EDITOR_ROOM_WEIGHT, Integer.toString(placement.weight()), x, arrow, y, size,
                session::cycleWeight);
            y -= line;
        }
        for (var named : NAMED) {
            text(Text.get(named.label), Palette.GOLD, x, y, size);
            y -= line;
            var value = session.chosen(named.ref);
            choice(null, value == null ? Text.get(Txt.EDITOR_NONE) : value, x, arrow, y, size,
                step -> session.cycle(named.ref, step));
            y -= line;
        }
        text(Text.get(Txt.EDITOR_POOLS), Palette.GOLD, x, y, size);
        y -= line;
        var pool = session.pool();
        button("<", x, y, size, () -> session.cyclePool(-1));
        text(pool == null ? Text.get(Txt.EDITOR_NONE) : pool, Color.WHITE, x + 10 * size, y, size);
        button(">", left + width - 10 * size, y, size, () -> session.cyclePool(1));
        y -= line;
        button(Text.get(Txt.EDITOR_NEW), x, y, size, session::newPool);
        if (pool != null) button(Text.get(Txt.EDITOR_DELETE), x + 24 * size, y, size, session::deletePool);
        y -= line;
        if (pool == null) {
            text(Text.get(Txt.EDITOR_NEED_POOL), DIM, x, y, size);
            return top - height;
        }
        for (var enemy : enemies) {
            int weight = session.map.weight(pool, enemy);
            text(enemy.id(), weight > 0 ? Color.WHITE : DIM, x, y, size);
            int right = left + width - 3 * size;
            button("+", right - 6 * size, y, size, () -> session.weigh(enemy, 1));
            var digits = String.valueOf(weight);
            text(digits, Color.WHITE, right - 10 * size - font.width(digits) * size, y, size);
            button("-", right - 24 * size, y, size, () -> session.weigh(enemy, -1));
            y -= line;
        }
        return top - height;
    }

    /**
     * A row with {@code value} between buttons stepping it back and on, after {@code label} if not null.
     */
    private void choice(Txt label, String value, int x, int arrow, int y, int size, IntConsumer step) {
        int at = x;
        if (label != null) {
            text(Text.get(label), DIM, x, y, size);
            at += 34 * size;
        }
        button("<", at, y, size, () -> step.accept(-1));
        text(value, Color.WHITE, at + 10 * size, y, size);
        button(">", arrow, y, size, () -> step.accept(1));
    }

    private void prompt(String name, int size, int w, int h) {
        var lines = new String[]{Text.get(Txt.EDITOR_SAVE_AS), name + "_", Text.get(Txt.EDITOR_SAVE_HINT)};
        int width = 0;
        for (var line : lines) width = Math.max(width, font.width(line) * size);
        width += 12 * size;
        int height = lines.length * LINE * size + 6 * size;
        int x = (w - width) / 2, y = (h - height) / 2;
        panels.add(new Rectangle(x, y, width, height));
        kit.rect(Palette.OUTLINE, 1, x - size, y - size, width + 2 * size, height + 2 * size);
        kit.rect(Palette.PANEL, 1, x, y, width, height);
        int baseline = y + height - 3 * size - PixelFont.HEIGHT * size;
        centered(lines[0], Palette.GOLD, w, baseline, size);
        centered(lines[1], Color.WHITE, w, baseline - LINE * size, size);
        centered(lines[2], DIM, w, baseline - 2 * LINE * size, size);
    }

    /**
     * A clickable label with its baseline-left corner at (x, y).
     */
    private void button(String label, int x, int y, int size, Runnable action) {
        int bw = font.width(label) * size + 4 * size, bh = PixelFont.HEIGHT * size + 4 * size;
        var area = new Rectangle(x - 2 * size, y - 2 * size, bw, bh);
        kit.rect(BUTTON, 1, area.x, area.y, area.width, area.height);
        text(label, Color.WHITE, x, y, size);
        buttons.add(new Button(area, action));
    }

    private void text(String text, Color color, int x, int y, int size) {
        kit.text(text, x, y, size, color, 1);
    }

    private void centered(String text, Color color, int w, int y, int size) {
        kit.text(text, Math.round((w - font.width(text) * size) / 2f), y, size, color, 1);
    }

    private static String format(float height) {
        return height == (int) height ? String.valueOf((int) height) : String.valueOf(height);
    }

    private record Named(MarkerKind.Ref ref, Txt label) {
    }

    private record Button(Rectangle area, Runnable action) {
    }
}
