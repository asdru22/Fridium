package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: a tree whose skills have no cells. Skills are squares in rows by depth, roots at the top, each with its
 * name under it, joined to what they need by lines (dashed where any one parent is enough): gold when unlocked, green
 * when they can be unlocked now, grey otherwise. A skill whose rival is unlocked is greyed out, its name too, and says
 * which rival on hover.
 */
final class DepthTreeLook implements TreeLook {
    private static final int NODE = 26;
    /**
     * Game pixels between the widest name's room in one column and in the next, and from a skill's bottom to the top of
     * the skill below it, which holds its name and the lines.
     */
    private static final int COL_GAP = 8, ROW_GAP = 24;
    /**
     * Game pixels from a skill's bottom to the top of its name under it.
     */
    private static final int NAME_GAP = 3;

    private final GamePixels canvas;
    private final SkillsComponent skills;
    private final Map<SkillNode, SkillTree.Cell> cells = new HashMap<>();
    private final int cols;
    private final int rows;
    /**
     * How many skills each row holds, so a short row is centered against the widest.
     */
    private final int[] colsIn;
    /**
     * Per frame: the widest name's room, and the game pixels from a column to the next.
     */
    private int nameRoom, colPitch;

    DepthTreeLook(GamePixels canvas, SkillsComponent skills) {
        this.canvas = canvas;
        this.skills = skills;
        var layout = skills.tree().layout();
        int r = 0;
        for (var cell : layout) {
            cells.put(cell.node(), cell);
            r = Math.max(r, cell.row() + 1);
        }
        rows = r;
        colsIn = new int[rows];
        for (var cell : layout) colsIn[cell.row()] = Math.max(colsIn[cell.row()], cell.col() + 1);
        int c = 0;
        for (var n : colsIn) c = Math.max(c, n);
        cols = c;
    }

    @Override
    public void measure() {
        nameRoom = NODE;
        for (var node : cells.keySet()) nameRoom = Math.max(nameRoom, canvas.kit().font().width(Text.skill(node)));
        colPitch = nameRoom + COL_GAP;
    }

    @Override
    public int width() {
        // A pixel each side for the skills' borders and the names' shadow.
        return (cols - 1) * colPitch + nameRoom + 2;
    }

    @Override
    public int height() {
        // The names under the bottom row count as part of the tree.
        return rows * NODE + (rows - 1) * ROW_GAP + NAME_GAP + PixelFont.HEIGHT + 4;
    }

    @Override
    public int x(SkillNode node) {
        var cell = cells.get(node);
        // A row with fewer skills than the widest is centered.
        return 1 + (nameRoom - NODE) / 2 + cell.col() * colPitch + (cols - colsIn[cell.row()]) * colPitch / 2;
    }

    @Override
    public int y(SkillNode node) {
        return 1 + cells.get(node).row() * (NODE + ROW_GAP);
    }

    @Override
    public int size(SkillNode node) {
        return NODE;
    }

    @Override
    public void drawBehind(int left, int top) {
        for (var node : skills.tree().nodes()) {
            var need = node.requires();
            for (var parent : need.parents()) line(left, top, parent, node, need.anyOne());
        }
    }

    /**
     * An elbow from under the name of {@code from} to the top edge of {@code to}, turning just above {@code to};
     * {@code dashed} for a parent that is one of several that would each do.
     */
    private void line(int left, int top, SkillNode from, SkillNode to, boolean dashed) {
        int nameDrop = NAME_GAP + PixelFont.HEIGHT + 3;
        int x1 = left + x(from) + NODE / 2, y1 = top - y(from) - NODE - nameDrop;
        int x2 = left + x(to) + NODE / 2, y2 = top - y(to);
        int mid = y2 + (ROW_GAP - nameDrop) / 2;
        var color = skills.has(from) ? Palette.GOLD : Palette.LOCKED;
        TreeLines.segment(canvas, color, x1, mid, 1, Math.max(1, y1 - mid), dashed);
        TreeLines.segment(canvas, color, Math.min(x1, x2), mid, Math.abs(x2 - x1) + 1, 1, dashed);
        TreeLines.segment(canvas, color, x2, y2, 1, Math.max(1, mid - y2), dashed);
    }

    @Override
    public void drawNode(SkillNode node, int x, int y, boolean hover) {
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
        canvas.framed(x, y, NODE, NODE, fill, hover ? Color.WHITE : Palette.OUTLINE);
        canvas.center(mark, x + NODE / 2, y + (NODE - PixelFont.HEIGHT) / 2, Palette.OUTLINE);
        if (rivalTaken) canvas.fill(Palette.SHADOW, x, y, NODE, NODE);
        canvas.center(Text.skill(node), x + NODE / 2, y - NAME_GAP - PixelFont.HEIGHT,
            rivalTaken ? Palette.LOCKED : Color.WHITE);
    }

    @Override
    public List<ItemTooltip.Line> tooltip(SkillNode node) {
        return skills.lockedBy(node).map(Shut.Rival::new)
            .map(rival -> List.of(new ItemTooltip.Line(ShutText.of(rival), Palette.DENIED)))
            .orElse(List.of());
    }

    @Override
    public Color tooltipOutline() {
        return Palette.LOCKED;
    }
}
