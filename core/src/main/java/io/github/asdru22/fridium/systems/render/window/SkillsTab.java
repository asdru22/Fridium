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
import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.systems.render.TextWrap;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.Descriptions;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Client side: the character window's skill tree, drawn by a {@link TreeLook}: {@link CellTreeLook} where skills have
 * cells, else {@link DepthTreeLook}. The skill points left show at the top right. Clicking a skill opens a window with
 * its description and cost, or why it is shut, and a Confirm button, which sends {@link Protocol.UnlockSkill}; the
 * server then answers with the new {@link Protocol.SkillState}. A tree larger than the tab is dragged with the mouse or
 * scrolled with the wheel ({@link Pan}), and clipped to the tab. Sizes are in game pixels.
 */
public final class SkillsTab implements WindowTab {
    /**
     * Game pixels one wheel notch scrolls the tree.
     */
    private static final int WHEEL_STEP = 16;
    private static final int POPUP_WIDTH = 170, PAD = 6, BUTTON_HEIGHT = 12, BUTTON_GAP = 8,
        BUTTON_WIDTH = (POPUP_WIDTH - 2 * PAD - BUTTON_GAP) / 2;
    /**
     * Game pixels from one text line's top to the next's.
     */
    private static final int LINE = PixelFont.LINE;
    private static final Color TEXT = Color.WHITE;
    private static final Color DIM = new Color(0f, 0f, 0f, 0.55f);
    /**
     * Game pixels of the skill point icon, a square as tall as a capital letter, and the gap between it and the text
     * after it.
     */
    private static final int ICON = 7, ICON_GAP = 2;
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
    private final TreeLook look;
    private final Pan pan = new Pan();

    /**
     * The skill whose window is open, or null.
     */
    private SkillNode selected;

    private final Rectangle view = new Rectangle();
    private final Rectangle bounds = new Rectangle(), popup = new Rectangle();
    private final Rectangle confirm = new Rectangle(), cancel = new Rectangle();
    /**
     * Per frame: where the tree's top-left corner is on screen.
     */
    private int left, top;

    public SkillsTab(GamePixels canvas, Ui ui, RawInput raw, GameClient client, SkillsComponent skills,
                     Supplier<StatsComponent> stats, TextureRegion icon,
                     Function<SkillNode, Optional<? extends TextureRegion>> skillIcons) {
        this.kit = canvas.kit();
        this.canvas = canvas;
        this.ui = ui;
        this.raw = raw;
        this.client = client;
        this.skills = skills;
        this.stats = stats;
        this.icon = icon;
        tooltip = new TooltipBox(canvas);
        look = skills.tree().placed() ? new CellTreeLook(canvas, skills, skillIcons)
            : new DepthTreeLook(canvas, skills);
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

        // The points keep their line; the tree is panned and clipped below it, under the look's header.
        look.measure();
        int clipHeight = area.h() - PixelFont.HEIGHT - 3;
        int viewHeight = clipHeight - look.headerHeight();
        view.set(area.x(), area.y(), area.w(), viewHeight);
        // The window of an open skill takes the click; a click that closes it must not also pick the skill under it.
        boolean modal = selected != null;
        boolean clicked = place(area.x(), area.y(), area.w(), viewHeight, modal);
        boolean inView = !modal && ui.hovering(view);

        SkillNode[] hovered = {null};
        canvas.clipped(area.x(), area.y(), area.w(), viewHeight, () -> {
            // What is behind first, so skills cover the ends of its lines.
            look.drawBehind(left, top);
            for (var node : skills.tree().nodes()) {
                int size = look.size(node);
                int x = left + look.x(node), y = top - look.y(node) - size;
                bounds.set(x, y, size, size);
                boolean hover = inView && ui.hovering(bounds);
                look.drawNode(node, x, y, hover);
                if (hover) hovered[0] = node;
            }
        });
        canvas.clipped(area.x(), area.y(), area.w(), clipHeight,
            () -> look.drawHeader(left, area.y() + clipHeight));
        if (modal) drawPopup();
        else if (hovered[0] != null) {
            if (clicked) selected = hovered[0];
            var lines = look.tooltip(hovered[0]);
            if (!lines.isEmpty()) tooltip.draw(lines, look.tooltipOutline(), 0);
        }
    }

    /**
     * Pans the tree by the mouse and places it in the view, whose bottom-left corner is {@code x, y}: centered while it
     * fits, else starting with the roots at the top. Returns whether the mouse was clicked without dragging.
     */
    private boolean place(int x, int y, int w, int h, boolean modal) {
        int treeWidth = look.width(), treeHeight = look.height();
        int overX = Math.max(0, treeWidth - w), overY = Math.max(0, treeHeight - h);

        boolean pressed = !modal && ui.area(view);
        boolean clicked = pan.drag(canvas.mouseX(), canvas.mouseY(), pressed, raw.buttonDown(Buttons.LEFT));
        if (!modal) pan.scroll(raw.scrolled() * WHEEL_STEP);
        pan.clamp(-overX / 2f, (overX + 1) / 2f, 0, overY);

        left = x + (w - treeWidth) / 2 + Math.round(pan.x());
        top = overY > 0 ? y + h + Math.round(pan.y()) : y + (h + treeHeight) / 2;
        return clicked;
    }

    private void drawPopup() {
        int width = canvas.width(), height = canvas.height();
        var node = selected;
        var lines = TextWrap.lines(kit.font(), Descriptions.of(node.description(), stats.get()), POPUP_WIDTH - 2 * PAD);
        boolean unlocked = skills.has(node);
        boolean canConfirm = skills.canUnlock(node);

        // Why it cannot be unlocked, or that it is, wrapped as names of needed skills can be long; may be blank.
        var status = unlocked ? Text.get(Txt.SKILLS_UNLOCKED) : skills.shut(node).map(ShutText::of).orElse("");
        var statusLines = TextWrap.lines(kit.font(), status, POPUP_WIDTH - 2 * PAD);
        var noteLines = look.notes(node).stream()
            .flatMap(note -> TextWrap.lines(kit.font(), note, POPUP_WIDTH - 2 * PAD).stream()).toList();

        int h = PAD + PixelFont.HEIGHT + 5 + lines.size() * LINE + 4 + (1 + noteLines.size() + Math.max(1, statusLines.size())) * LINE + 5 + BUTTON_HEIGHT + PAD;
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
        for (var line : noteLines) {
            canvas.text(line, x + PAD, top - PixelFont.HEIGHT, Palette.DENIED);
            top -= LINE;
        }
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
