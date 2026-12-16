package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Client side: the skill tree screen. K opens and closes it; while it is open it covers the game and takes the mouse
 * ({@link #isOpen}). Skills are squares in columns by depth, joined to what they need by lines: gold when unlocked,
 * green when they can be unlocked now, grey otherwise. Clicking one opens a window with its description and cost and a
 * Confirm button, which sends {@link Protocol.UnlockSkill}; the server then answers with the new
 * {@link Protocol.SkillState}. Closed, it only shows a "K: SKILLS" hint with the points to spend. Sizes are in game
 * pixels, drawn as whole screen pixels like {@link PlayerHudSystem}. Add it after the HUD, so it is on top.
 */
public final class SkillTreeSystem implements GameSystem {
    private static final int NODE = 26;
    /**
     * Game pixels between a column and the next, and between a row and the next, not counting the skill's own size.
     */
    private static final int COL_GAP = 56, ROW_GAP = 16;
    /**
     * Game pixels from the window's edge to the panel.
     */
    private static final int MARGIN = 8;
    private static final int POPUP_WIDTH = 140, PAD = 6, BUTTON_WIDTH = 60, BUTTON_HEIGHT = 12, BUTTON_GAP = 8;
    /**
     * Game pixels from one text line's top to the next's.
     */
    private static final int LINE = PixelFont.HEIGHT + 2;
    private static final Color TEXT = Color.WHITE;
    private static final Color DIM = new Color(0f, 0f, 0f, 0.55f);
    /**
     * Game pixels of the skill point icon, a square as tall as a text line plus its one pixel border, and the gap
     * between it and the text after it.
     */
    private static final int ICON = 7, ICON_GAP = 2;

    private final PixelKit kit;
    private final Viewport viewport;
    private final GameClient client;
    private final SkillsComponent skills;
    private final TextureRegion icon;
    private final List<SkillTree.Cell> cells;
    private final Map<SkillNode, SkillTree.Cell> byNode = new HashMap<>();
    private final int cols;
    private final int rows;
    /**
     * How many skills each column holds, so a short column is centered against the tallest.
     */
    private final int[] rowsIn;

    private boolean open;
    /**
     * The skill whose window is open, or null.
     */
    private SkillNode selected;

    /**
     * Per frame: game pixels per screen pixel inverse (the whole-number scale), the mouse in game pixels with the origin
     * at the window's bottom-left corner, whether it was just clicked, and where the tree starts.
     */
    private int size;
    private float mouseX, mouseY;
    private boolean click;
    private int originX, topY;

    public SkillTreeSystem(PixelKit kit, Viewport viewport, GameClient client, SkillsComponent skills, TextureRegion icon) {
        this.kit = kit;
        this.viewport = viewport;
        this.client = client;
        this.skills = skills;
        this.icon = icon;
        cells = skills.tree().layout();
        int c = 0;
        for (var cell : cells) {
            byNode.put(cell.node(), cell);
            c = Math.max(c, cell.col() + 1);
        }
        cols = c;
        rowsIn = new int[cols];
        for (var cell : cells) rowsIn[cell.col()] = Math.max(rowsIn[cell.col()], cell.row() + 1);
        int r = 0;
        for (var n : rowsIn) r = Math.max(r, n);
        rows = r;
    }

    public boolean isOpen() {
        return open;
    }

    /**
     * Goes back one step: closes the skill's window if it is open, else the screen. Returns false if neither was open.
     */
    public boolean back() {
        if (selected != null) {
            selected = null;
            return true;
        }
        if (open) {
            open = false;
            return true;
        }
        return false;
    }

    @Override
    public void update(World world, float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.K)) {
            open = !open;
            selected = null;
        }
        size = Math.max(1, Math.round(Iso.scale(viewport)));
        int width = Gdx.graphics.getWidth() / size, height = Gdx.graphics.getHeight() / size;
        mouseX = Gdx.input.getX() / (float) size;
        mouseY = (Gdx.graphics.getHeight() - Gdx.input.getY()) / (float) size;
        click = open && Gdx.input.isButtonJustPressed(Buttons.LEFT);

        kit.beginScreen();
        if (open) drawScreen(width, height);
        else drawHint(width, height);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    private void drawHint(int width, int height) {
        int points = skills.points();
        var color = points > 0 ? Palette.GOLD : TEXT;
        iconText(String.valueOf(skills.points()), width - MARGIN, height - MARGIN - PixelFont.HEIGHT, color);
    }

    private void drawScreen(int width, int height) {
        int px = MARGIN, py = MARGIN, pw = width - 2 * MARGIN, ph = height - 2 * MARGIN;
        framed(px, py, pw, ph, Palette.PANEL, Palette.OUTLINE);
        text("SKILLS", px + PAD, py + ph - PAD - PixelFont.HEIGHT, Palette.GOLD);
        iconText(String.valueOf(skills.points()), px + pw - PAD, py + ph - PAD - PixelFont.HEIGHT, Palette.GOLD);
        var hint = "CLICK A SKILL    K: CLOSE";
        text(hint, px + (pw - kit.font().width(hint)) / 2, py + PAD, Palette.LOCKED);

        int treeWidth = cols * NODE + (cols - 1) * COL_GAP;
        int treeHeight = rows * NODE + (rows - 1) * ROW_GAP;
        originX = (width - treeWidth) / 2;
        topY = height / 2 + treeHeight / 2;

        // Lines first, so skills cover their ends.
        for (var cell : cells) {
            for (var need : cell.node().requires()) line(byNode.get(need), cell);
        }
        // The window of an open skill takes the click; a click that closes it must not also pick the skill under it.
        boolean modal = selected != null;
        for (var cell : cells) {
            if (drawNode(cell, !modal) && click) selected = cell.node();
        }
        if (modal) drawPopup(width, height);
    }

    private int nodeX(SkillTree.Cell cell) {
        return originX + cell.col() * (NODE + COL_GAP);
    }

    /**
     * Bottom edge of the skill; a column with fewer skills than the tallest is centered.
     */
    private int nodeY(SkillTree.Cell cell) {
        int pitch = NODE + ROW_GAP;
        int offset = (rows - rowsIn[cell.col()]) * pitch / 2;
        return topY - offset - cell.row() * pitch - NODE;
    }

    /**
     * An elbow from the right edge of {@code from} to the left edge of {@code to}.
     */
    private void line(SkillTree.Cell from, SkillTree.Cell to) {
        int x1 = nodeX(from) + NODE, y1 = nodeY(from) + NODE / 2;
        int x2 = nodeX(to), y2 = nodeY(to) + NODE / 2;
        int mid = x1 + (x2 - x1) / 2;
        var color = skills.has(from.node()) ? Palette.GOLD : Palette.LOCKED;
        fill(color, x1, y1, Math.max(1, mid - x1), 1);
        fill(color, mid, Math.min(y1, y2), 1, Math.abs(y2 - y1) + 1);
        fill(color, mid, y2, Math.max(1, x2 - mid), 1);
    }

    /**
     * Draws the skill; returns whether the mouse is over it and it can be picked.
     */
    private boolean drawNode(SkillTree.Cell cell, boolean pickable) {
        var node = cell.node();
        int x = nodeX(cell), y = nodeY(cell);
        boolean hover = pickable && over(x, y, NODE, NODE);
        Color fill;
        String mark;
        if (skills.has(node)) {
            fill = Palette.GOLD;
            mark = "OK";
        } else {
            fill = skills.canUnlock(node) ? Palette.READY : Palette.LOCKED;
            mark = String.valueOf(node.cost());
        }
        framed(x, y, NODE, NODE, fill, hover ? TEXT : Palette.OUTLINE);
        center(mark, x + NODE / 2, y + (NODE - PixelFont.HEIGHT) / 2, Palette.OUTLINE);
        center(node.name().toUpperCase(), x + NODE / 2, y - 3 - PixelFont.HEIGHT, TEXT);
        return hover;
    }

    private void drawPopup(int width, int height) {
        var node = selected;
        var lines = wrap(node.description().toUpperCase(), POPUP_WIDTH - 2 * PAD);
        var missing = node.requires().stream().filter(r -> !skills.has(r))
            .map(r -> r.name().toUpperCase()).collect(Collectors.joining(", "));
        boolean unlocked = skills.has(node);
        boolean affordable = skills.points() >= node.cost();
        boolean canConfirm = skills.canUnlock(node);

        int h = PAD + PixelFont.HEIGHT + 5 + lines.size() * LINE + 4 + 2 * LINE + 5 + BUTTON_HEIGHT + PAD;
        int x = (width - POPUP_WIDTH) / 2, y = (height - h) / 2;
        int confirmX = x + PAD, cancelX = confirmX + BUTTON_WIDTH + BUTTON_GAP, buttonY = y + PAD;

        if (click) {
            if (canConfirm && over(confirmX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT)) {
                var request = new Protocol.UnlockSkill();
                request.id = node.id();
                client.send(request);
                selected = null;
            } else if (over(cancelX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT) || !over(x, y, POPUP_WIDTH, h)) {
                selected = null;
            }
        }

        fill(DIM, 0, 0, width, height);
        framed(x, y, POPUP_WIDTH, h, Palette.PANEL, Palette.GOLD);
        int top = y + h - PAD;
        text(node.name().toUpperCase(), x + PAD, top - PixelFont.HEIGHT, Palette.GOLD);
        // An ability's clicks, on the opposite side of the title.
        var clicks = node.clicks();
        if (clicks != null)
            text(clicks, x + POPUP_WIDTH - PAD - kit.font().width(clicks), top - PixelFont.HEIGHT, Palette.GOLD);
        top -= PixelFont.HEIGHT + 5;
        for (var line : lines) {
            text(line, x + PAD, top - PixelFont.HEIGHT, TEXT);
            top -= LINE;
        }
        top -= 4;
        icon(x + PAD, top - PixelFont.HEIGHT);
        text("COST: " + node.cost() + (node.cost() == 1 ? " POINT" : " POINTS"), x + PAD + ICON + ICON_GAP,
            top - PixelFont.HEIGHT, TEXT);
        top -= LINE;
        if (unlocked) text("UNLOCKED", x + PAD, top - PixelFont.HEIGHT, Palette.GOLD);
        else if (!missing.isEmpty()) text("NEEDS: " + missing, x + PAD, top - PixelFont.HEIGHT, Palette.DENIED);
        else if (!affordable) text("NOT ENOUGH POINTS", x + PAD, top - PixelFont.HEIGHT, Palette.DENIED);

        button("CONFIRM", confirmX, buttonY, canConfirm);
        button("CANCEL", cancelX, buttonY, true);
    }

    private void button(String label, int x, int y, boolean enabled) {
        boolean hover = enabled && over(x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        framed(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, enabled ? Palette.READY : Palette.LOCKED, hover ? TEXT : Palette.OUTLINE);
        center(label, x + BUTTON_WIDTH / 2, y + (BUTTON_HEIGHT - PixelFont.HEIGHT) / 2, TEXT);
    }

    /**
     * Breaks {@code text} into lines at most {@code maxWidth} game pixels wide, at spaces.
     */
    private List<String> wrap(String text, int maxWidth) {
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        for (var word : text.split(" ")) {
            if (!line.isEmpty() && kit.font().width(line + " " + word) > maxWidth) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    private boolean over(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /**
     * A rectangle in game pixels, origin at the window's bottom-left corner.
     */
    private void fill(Color c, int x, int y, int w, int h) {
        kit.rect(c, 1, x * size, y * size, w * size, h * size);
    }

    /**
     * {@code inside} with a one game pixel border of {@code border} around it.
     */
    private void framed(int x, int y, int w, int h, Color inside, Color border) {
        fill(border, x - 1, y - 1, w + 2, h + 2);
        fill(inside, x, y, w, h);
    }

    private void text(String text, int x, int baseline, Color color) {
        kit.text(text, x * size, baseline * size, size, color, 1);
    }

    /**
     * {@code text} ending at {@code right}, with the skill point icon before it.
     */
    private void iconText(String text, int right, int baseline, Color color) {
        int x = right - kit.font().width(text);
        text(text, x, baseline, color);
        icon(x - ICON_GAP - ICON, baseline);
    }

    /**
     * The skill point icon with its left edge at {@code x}, centered on a text line whose baseline is {@code baseline}.
     */
    private void icon(int x, int baseline) {
        kit.batch().setColor(Color.WHITE);
        kit.batch().draw(icon, x * size, (baseline - (ICON - PixelFont.HEIGHT) / 2) * size, ICON * size, ICON * size);
    }

    private void center(String text, int centerX, int baseline, Color color) {
        text(text, centerX - kit.font().width(text) / 2, baseline, color);
    }
}
