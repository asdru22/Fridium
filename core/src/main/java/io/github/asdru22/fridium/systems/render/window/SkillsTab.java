package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.ItemTooltip;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.systems.render.TextWrap;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Client side: the character window's skill tree. Skills are squares in columns by depth, joined to what they need by
 * lines (dashed where any one parent is enough): gold when unlocked, green when they can be unlocked now, grey
 * otherwise. A skill whose rival (same combo) is unlocked is greyed out, its name too, and says which rival on hover.
 * The skill points left show at the top right. Clicking a skill opens a window with its description and cost and a Confirm button, which sends
 * {@link Protocol.UnlockSkill}; the server then answers with the new {@link Protocol.SkillState}. Sizes are in game
 * pixels.
 */
public final class SkillsTab implements WindowTab {
    private static final int NODE = 26;
    /**
     * Game pixels between a column and the next, and between a row and the next, not counting the skill's own size.
     */
    private static final int COL_GAP = 56, ROW_GAP = 16;
    private static final int POPUP_WIDTH = 140, PAD = 6, BUTTON_WIDTH = 60, BUTTON_HEIGHT = 12, BUTTON_GAP = 8;
    /**
     * Game pixels from one text line's top to the next's.
     */
    private static final int LINE = PixelFont.HEIGHT + 2;
    /**
     * Game pixels from a skill's bottom to the top of its name under it.
     */
    private static final int NAME_GAP = 3;
    private static final Color TEXT = Color.WHITE;
    private static final Color DIM = new Color(0f, 0f, 0f, 0.55f);
    /**
     * Game pixels of the skill point icon, a square as tall as a text line plus its one pixel border, and the gap
     * between it and the text after it.
     */
    private static final int ICON = 7, ICON_GAP = 2;
    /**
     * Game pixels of each dash, and of each gap, in a line to a parent that is one of several that would each do.
     */
    private static final int DASH = 2;

    private final PixelKit kit;
    private final GamePixels canvas;
    private final Ui ui;
    private final GameClient client;
    private final SkillsComponent skills;
    private final TextureRegion icon;
    private final TooltipBox tooltip;
    private final List<SkillTree.Cell> cells;
    private final Map<SkillNode, SkillTree.Cell> byNode = new HashMap<>();
    private final int cols;
    private final int rows;
    /**
     * How many skills each column holds, so a short column is centered against the tallest.
     */
    private final int[] rowsIn;

    /**
     * The skill whose window is open, or null.
     */
    private SkillNode selected;

    private final Rectangle bounds = new Rectangle(), popup = new Rectangle();
    private final Rectangle confirm = new Rectangle(), cancel = new Rectangle();
    /**
     * Per frame: where the tree starts.
     */
    private int originX, topY;

    public SkillsTab(GamePixels canvas, Ui ui, GameClient client, SkillsComponent skills, TextureRegion icon) {
        this.kit = canvas.kit();
        this.canvas = canvas;
        this.ui = ui;
        this.client = client;
        this.skills = skills;
        this.icon = icon;
        tooltip = new TooltipBox(canvas);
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

    @Override
    public Txt title() {
        return Txt.WINDOW_SKILLS;
    }

    @Override
    public Action key() {
        return Action.SKILLS;
    }

    /**
     * Closes the skill's window, if one is open.
     */
    @Override
    public boolean back() {
        if (selected == null) return false;
        selected = null;
        return true;
    }

    @Override
    public void reset() {
        selected = null;
    }

    @Override
    public void draw(World world, float delta, Area area) {
        iconText(String.valueOf(skills.points()), area.right(), area.top() - PixelFont.HEIGHT, Palette.GOLD);

        int treeWidth = cols * NODE + (cols - 1) * COL_GAP;
        int treeHeight = rows * NODE + (rows - 1) * ROW_GAP;
        // The names under the bottom row count as part of the tree.
        int drawnHeight = treeHeight + NAME_GAP + PixelFont.HEIGHT;
        originX = area.x() + (area.w() - treeWidth) / 2;
        topY = area.y() + (area.h() + drawnHeight) / 2;

        // Lines first, so skills cover their ends.
        for (var cell : cells) {
            var need = cell.node().requires();
            for (var parent : need.parents()) line(byNode.get(parent), cell, need.anyOne());
        }
        // The window of an open skill takes the click; a click that closes it must not also pick the skill under it.
        boolean modal = selected != null;
        SkillNode lockedHover = null;
        for (var cell : cells) {
            if (drawNode(cell, !modal)) selected = cell.node();
            bounds.set(nodeX(cell), nodeY(cell), NODE, NODE);
            if (!modal && ui.hovering(bounds) && skills.lockedBy(cell.node()) != null) lockedHover = cell.node();
        }
        if (modal) drawPopup();
        else if (lockedHover != null) {
            var line = Text.get(Txt.SKILLS_LOCKED_BY, Text.skill(skills.lockedBy(lockedHover)));
            tooltip.draw(List.of(new ItemTooltip.Line(line, Palette.DENIED)), Palette.LOCKED, 0);
        }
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
     * An elbow from the right edge of {@code from} to the left edge of {@code to}; {@code dashed} for a parent that is
     * one of several that would each do.
     */
    private void line(SkillTree.Cell from, SkillTree.Cell to, boolean dashed) {
        int x1 = nodeX(from) + NODE, y1 = nodeY(from) + NODE / 2;
        int x2 = nodeX(to), y2 = nodeY(to) + NODE / 2;
        int mid = x1 + (x2 - x1) / 2;
        var color = skills.has(from.node()) ? Palette.GOLD : Palette.LOCKED;
        segment(color, x1, y1, Math.max(1, mid - x1), 1, dashed);
        segment(color, mid, Math.min(y1, y2), 1, Math.abs(y2 - y1) + 1, dashed);
        segment(color, mid, y2, Math.max(1, x2 - mid), 1, dashed);
    }

    /**
     * A one pixel wide line, {@code w} by {@code h} game pixels; dashed in runs of {@link #DASH} pixels on and off.
     */
    private void segment(Color color, int x, int y, int w, int h, boolean dashed) {
        if (!dashed) {
            canvas.fill(color, x, y, w, h);
            return;
        }
        boolean across = w >= h;
        int length = across ? w : h;
        for (int at = 0; at < length; at += 2 * DASH) {
            int run = Math.min(DASH, length - at);
            if (across) canvas.fill(color, x + at, y, run, h);
            else canvas.fill(color, x, y + at, w, run);
        }
    }

    /**
     * Draws the skill; returns whether it was clicked while it can be picked.
     */
    private boolean drawNode(SkillTree.Cell cell, boolean pickable) {
        var node = cell.node();
        int x = nodeX(cell), y = nodeY(cell);
        bounds.set(x, y, NODE, NODE);
        boolean hover = pickable && ui.hovering(bounds);
        boolean clicked = pickable && ui.area(bounds);
        Color fill;
        String mark;
        boolean rivalTaken = skills.lockedBy(node) != null;
        if (skills.has(node)) {
            fill = Palette.GOLD;
            mark = Text.get(Txt.SKILLS_OK);
        } else {
            fill = skills.canUnlock(node) ? Palette.READY : Palette.LOCKED;
            mark = String.valueOf(node.cost());
        }
        canvas.framed(x, y, NODE, NODE, fill, hover ? TEXT : Palette.OUTLINE);
        canvas.center(mark, x + NODE / 2, y + (NODE - PixelFont.HEIGHT) / 2, Palette.OUTLINE);
        if (rivalTaken) canvas.fill(DIM, x, y, NODE, NODE);
        canvas.center(Text.skill(node), x + NODE / 2, y - NAME_GAP - PixelFont.HEIGHT, rivalTaken ? Palette.LOCKED : TEXT);
        return clicked;
    }

    private void drawPopup() {
        int width = canvas.width(), height = canvas.height();
        var node = selected;
        var lines = TextWrap.lines(kit.font(), node.description(), POPUP_WIDTH - 2 * PAD);
        var need = node.requires();
        // For an any-of need nothing is missing once one parent is unlocked; until then, every parent would do.
        var missing = need.met(unlockedParents(node)) ? "" : need.parents().stream().filter(r -> !skills.has(r))
            .map(Text::skill).collect(Collectors.joining(", "));
        var rival = skills.lockedBy(node);
        boolean unlocked = skills.has(node);
        boolean affordable = skills.points() >= node.cost();
        boolean canConfirm = skills.canUnlock(node);

        int h = PAD + PixelFont.HEIGHT + 5 + lines.size() * LINE + 4 + 2 * LINE + 5 + BUTTON_HEIGHT + PAD;
        int x = (width - POPUP_WIDTH) / 2, y = (height - h) / 2;
        int confirmX = x + PAD, cancelX = confirmX + BUTTON_WIDTH + BUTTON_GAP, buttonY = y + PAD;

        canvas.fill(DIM, 0, 0, width, height);
        canvas.framed(x, y, POPUP_WIDTH, h, Palette.PANEL, Palette.GOLD);
        int top = y + h - PAD;
        canvas.text(Text.skill(node), x + PAD, top - PixelFont.HEIGHT, Palette.GOLD);
        // An ability's clicks, on the opposite side of the title.
        var clicks = node.clicks();
        if (clicks != null)
            canvas.text(clicks, x + POPUP_WIDTH - PAD - kit.font().width(clicks), top - PixelFont.HEIGHT, Palette.GOLD);
        top -= PixelFont.HEIGHT + 5;
        for (var line : lines) {
            canvas.text(line, x + PAD, top - PixelFont.HEIGHT, TEXT);
            top -= LINE;
        }
        top -= 4;
        icon(x + PAD, top - PixelFont.HEIGHT);
        canvas.text(Text.get(node.cost() == 1 ? Txt.SKILLS_COST_ONE : Txt.SKILLS_COST, node.cost()), x + PAD + ICON + ICON_GAP,
            top - PixelFont.HEIGHT, TEXT);
        top -= LINE;
        if (unlocked) canvas.text(Text.get(Txt.SKILLS_UNLOCKED), x + PAD, top - PixelFont.HEIGHT, Palette.GOLD);
        else if (rival != null)
            canvas.text(Text.get(Txt.SKILLS_LOCKED_BY, Text.skill(rival)), x + PAD, top - PixelFont.HEIGHT, Palette.DENIED);
        else if (!missing.isEmpty())
            canvas.text(Text.get(need.anyOne() ? Txt.SKILLS_NEEDS_ANY : Txt.SKILLS_NEEDS, missing), x + PAD,
                top - PixelFont.HEIGHT, Palette.DENIED);
        else if (!affordable) canvas.text(Text.get(Txt.SKILLS_NOT_ENOUGH), x + PAD, top - PixelFont.HEIGHT, Palette.DENIED);

        popup.set(x, y, POPUP_WIDTH, h);
        confirm.set(confirmX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        cancel.set(cancelX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        boolean confirmed = ui.button(confirm, Txt.SKILLS_CONFIRM, canConfirm);
        boolean cancelled = ui.button(cancel, Txt.SKILLS_CANCEL, true);
        if (confirmed) {
            var request = new Protocol.UnlockSkill();
            request.id = node.id();
            client.send(request);
        }
        if (confirmed || cancelled || ui.clickedOutside(popup)) selected = null;
    }

    /**
     * The parents of {@code node} that are unlocked.
     */
    private List<SkillNode> unlockedParents(SkillNode node) {
        return node.requires().parents().stream().filter(skills::has).toList();
    }

    /**
     * {@code text} ending at {@code right}, with the skill point icon before it.
     */
    private void iconText(String text, int right, int baseline, Color color) {
        int x = right - kit.font().width(text);
        canvas.text(text, x, baseline, color);
        icon(x - ICON_GAP - ICON, baseline);
    }

    /**
     * The skill point icon with its left edge at {@code x}, centered on a text line whose baseline is {@code baseline}.
     */
    private void icon(int x, int baseline) {
        int drop = (ICON - PixelFont.HEIGHT) / 2;
        canvas.draw(icon, x, baseline - drop, ICON, ICON);
    }
}
