package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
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
import io.github.asdru22.fridium.ui.Descriptions;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Client side: the character window's skill tree. Skills are squares in rows by depth, roots at the top, joined to what
 * they need by lines (dashed where any one parent is enough): gold when unlocked, green when they can be unlocked now, grey
 * otherwise. A skill whose rival (same combo) is unlocked is greyed out, its name too, and says which rival on hover.
 * The skill points left show at the top right. Clicking a skill opens a window with its description and cost and a Confirm button, which sends
 * {@link Protocol.UnlockSkill}; the server then answers with the new {@link Protocol.SkillState}. A tree larger than
 * the tab is dragged with the mouse or scrolled with the wheel ({@link Pan}), and clipped to the tab. Sizes are in game
 * pixels.
 */
public final class SkillsTab implements WindowTab {
    private static final int NODE = 26;
    /**
     * Game pixels between the widest name's room in one column and in the next, and from a skill's bottom to the top of
     * the skill below it, which holds its name and the lines.
     */
    private static final int COL_GAP = 8, ROW_GAP = 24;
    /**
     * Game pixels one wheel notch scrolls the tree.
     */
    private static final int WHEEL_STEP = 16;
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
    private final RawInput raw;
    private final GameClient client;
    private final SkillsComponent skills;
    /**
     * The own hero's stats, which a skill's description names its numbers from.
     */
    private final Supplier<StatsComponent> stats;
    private final TextureRegion icon;
    private final TooltipBox tooltip;
    private final List<SkillTree.Cell> cells;
    private final Map<SkillNode, SkillTree.Cell> byNode = new HashMap<>();
    private final int cols;
    private final int rows;
    /**
     * How many skills each row holds, so a short row is centered against the widest.
     */
    private final int[] colsIn;
    private final Pan pan = new Pan();

    /**
     * The skill whose window is open, or null.
     */
    private SkillNode selected;

    private final Rectangle view = new Rectangle();
    private final Rectangle bounds = new Rectangle(), popup = new Rectangle();
    private final Rectangle confirm = new Rectangle(), cancel = new Rectangle();
    /**
     * Per frame: where the tree starts, and the game pixels from a column to the next.
     */
    private int originX, topY, colPitch;

    public SkillsTab(GamePixels canvas, Ui ui, RawInput raw, GameClient client, SkillsComponent skills,
                     Supplier<StatsComponent> stats, TextureRegion icon) {
        this.kit = canvas.kit();
        this.canvas = canvas;
        this.ui = ui;
        this.raw = raw;
        this.client = client;
        this.skills = skills;
        this.stats = stats;
        this.icon = icon;
        tooltip = new TooltipBox(canvas);
        cells = skills.tree().layout();
        int r = 0;
        for (var cell : cells) {
            byNode.put(cell.node(), cell);
            r = Math.max(r, cell.row() + 1);
        }
        rows = r;
        colsIn = new int[rows];
        for (var cell : cells) colsIn[cell.row()] = Math.max(colsIn[cell.row()], cell.col() + 1);
        int c = 0;
        for (var n : colsIn) c = Math.max(c, n);
        cols = c;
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
        pan.release();
    }

    @Override
    public void draw(World world, float delta, Area area) {
        iconText(String.valueOf(skills.points()), area.right(), area.top() - PixelFont.HEIGHT, Palette.GOLD);

        // The points keep their line; the tree is panned and clipped below it.
        int viewHeight = area.h() - PixelFont.HEIGHT - 3;
        view.set(area.x(), area.y(), area.w(), viewHeight);
        // The window of an open skill takes the click; a click that closes it must not also pick the skill under it.
        boolean modal = selected != null;
        boolean clicked = place(area.x(), area.y(), area.w(), viewHeight, modal);
        boolean inView = !modal && ui.hovering(view);

        SkillNode[] hovered = {null};
        canvas.clipped(area.x(), area.y(), area.w(), viewHeight, () -> {
            // Lines first, so skills cover their ends.
            for (var cell : cells) {
                var need = cell.node().requires();
                for (var parent : need.parents()) line(byNode.get(parent), cell, need.anyOne());
            }
            for (var cell : cells)
                if (drawNode(cell, inView)) hovered[0] = cell.node();
        });
        if (modal) drawPopup();
        else if (hovered[0] != null) {
            if (clicked) selected = hovered[0];
            skills.lockedBy(hovered[0]).ifPresent(rival ->
                tooltip.draw(List.of(new ItemTooltip.Line(lockedBy(rival), Palette.DENIED)), Palette.LOCKED, 0));
        }
    }

    /**
     * Pans the tree by the mouse and places it in the view, whose bottom-left corner is {@code x, y}: centered while it
     * fits, else starting with the roots at the top. Returns whether the mouse was clicked without dragging.
     */
    private boolean place(int x, int y, int w, int h, boolean modal) {
        int nameRoom = NODE;
        for (var cell : cells) nameRoom = Math.max(nameRoom, kit.font().width(Text.skill(cell.node())));
        colPitch = nameRoom + COL_GAP;
        // A pixel each side for the skills' borders and the names' shadow.
        int treeWidth = (cols - 1) * colPitch + nameRoom + 2;
        // The names under the bottom row count as part of the tree.
        int treeHeight = rows * NODE + (rows - 1) * ROW_GAP + NAME_GAP + PixelFont.HEIGHT + 3;
        int overX = Math.max(0, treeWidth - w), overY = Math.max(0, treeHeight - h);

        boolean pressed = !modal && ui.area(view);
        boolean clicked = pan.drag(canvas.mouseX(), canvas.mouseY(), pressed, raw.buttonDown(Buttons.LEFT));
        if (!modal) pan.scroll(raw.scrolled() * WHEEL_STEP);
        pan.clamp(-overX / 2f, (overX + 1) / 2f, 0, overY);

        originX = x + (w - treeWidth) / 2 + 1 + (nameRoom - NODE) / 2 + Math.round(pan.x());
        int top = overY > 0 ? y + h + Math.round(pan.y()) : y + (h + treeHeight) / 2;
        topY = top - 1;
        return clicked;
    }

    /**
     * A row with fewer skills than the widest is centered.
     */
    private int nodeX(SkillTree.Cell cell) {
        return originX + cell.col() * colPitch + (cols - colsIn[cell.row()]) * colPitch / 2;
    }

    /**
     * Bottom edge of the skill.
     */
    private int nodeY(SkillTree.Cell cell) {
        return topY - cell.row() * (NODE + ROW_GAP) - NODE;
    }

    /**
     * An elbow from under the name of {@code from} to the top edge of {@code to}, turning just above {@code to};
     * {@code dashed} for a parent that is one of several that would each do.
     */
    private void line(SkillTree.Cell from, SkillTree.Cell to, boolean dashed) {
        int nameDrop = NAME_GAP + PixelFont.HEIGHT + 2;
        int x1 = nodeX(from) + NODE / 2, y1 = nodeY(from) - nameDrop;
        int x2 = nodeX(to) + NODE / 2, y2 = nodeY(to) + NODE;
        int mid = y2 + (ROW_GAP - nameDrop) / 2;
        var color = skills.has(from.node()) ? Palette.GOLD : Palette.LOCKED;
        segment(color, x1, mid, 1, Math.max(1, y1 - mid), dashed);
        segment(color, Math.min(x1, x2), mid, Math.abs(x2 - x1) + 1, 1, dashed);
        segment(color, x2, y2, 1, Math.max(1, mid - y2), dashed);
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
     * Draws the skill; returns whether the mouse is on it while it can be picked.
     */
    private boolean drawNode(SkillTree.Cell cell, boolean pickable) {
        var node = cell.node();
        int x = nodeX(cell), y = nodeY(cell);
        bounds.set(x, y, NODE, NODE);
        boolean hover = pickable && ui.hovering(bounds);
        Color fill;
        String mark;
        boolean rivalTaken = skills.lockedBy(node).isPresent();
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
        return hover;
    }

    /**
     * The line telling that {@code rival}, unlocked, keeps a skill locked for good.
     */
    private static String lockedBy(SkillNode rival) {
        return Text.get(Txt.SKILLS_LOCKED_BY, Text.skill(rival));
    }

    private void drawPopup() {
        int width = canvas.width(), height = canvas.height();
        var node = selected;
        var lines = TextWrap.lines(kit.font(), Descriptions.of(node.description(), stats.get()), POPUP_WIDTH - 2 * PAD);
        var need = node.requires();
        // For an any-of need nothing is missing once one parent is unlocked; until then, every parent would do.
        var missing = need.met(unlockedParents(node)) ? "" : need.parents().stream().filter(r -> !skills.has(r))
            .map(Text::skill).collect(Collectors.joining(", "));
        var rival = skills.lockedBy(node);
        boolean unlocked = skills.has(node);
        boolean affordable = skills.points() >= node.cost();
        boolean canConfirm = skills.canUnlock(node);

        // Why it cannot be unlocked, or that it is, wrapped as names of needed skills can be long; may be blank.
        var status = unlocked ? Text.get(Txt.SKILLS_UNLOCKED) : rival.isPresent() ? lockedBy(rival.get())
            : !missing.isEmpty() ? Text.get(need.anyOne() ? Txt.SKILLS_NEEDS_ANY : Txt.SKILLS_NEEDS, missing)
            : affordable ? "" : Text.get(Txt.SKILLS_NOT_ENOUGH);
        var statusLines = TextWrap.lines(kit.font(), status, POPUP_WIDTH - 2 * PAD);

        int h = PAD + PixelFont.HEIGHT + 5 + lines.size() * LINE + 4 + (1 + Math.max(1, statusLines.size())) * LINE + 5 + BUTTON_HEIGHT + PAD;
        int x = (width - POPUP_WIDTH) / 2, y = (height - h) / 2;
        int confirmX = x + PAD, cancelX = confirmX + BUTTON_WIDTH + BUTTON_GAP, buttonY = y + PAD;

        canvas.fill(DIM, 0, 0, width, height);
        canvas.framed(x, y, POPUP_WIDTH, h, Palette.PANEL, Palette.GOLD);
        int top = y + h - PAD;
        canvas.text(Text.skill(node), x + PAD, top - PixelFont.HEIGHT, Palette.GOLD);
        // An ability's clicks, on the opposite side of the title.
        int titleY = top - PixelFont.HEIGHT;
        node.clicks().ifPresent(clicks ->
            canvas.text(clicks, x + POPUP_WIDTH - PAD - kit.font().width(clicks), titleY, Palette.GOLD));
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
        for (var line : statusLines) {
            canvas.text(line, x + PAD, top - PixelFont.HEIGHT, unlocked ? Palette.GOLD : Palette.DENIED);
            top -= LINE;
        }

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
