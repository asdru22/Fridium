package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RoleLooks;
import io.github.asdru22.fridium.render.SkillFrames;
import io.github.asdru22.fridium.systems.render.ItemTooltip;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Client side: a tree whose skills have cells. Each sits at its cell, showing its icon, or its cost while it has none,
 * in a {@link SkillFrames frame} telling its kind; the frame is gold when unlocked, green when it can be unlocked now,
 * grey otherwise. Lines run from parent to child, a dashed one joins rival changes, each archetype's region is tinted
 * and headed by its counter and next gate, and a skill's name shows on hover.
 */
final class CellTreeLook implements TreeLook {
    /**
     * Game pixels from a column to the next and from a row to the next; even, as lines turn halfway.
     */
    private static final int COL_PITCH = 30, ROW_PITCH = 30;
    /**
     * Game pixels around the cells, for the outlines of the outer skills.
     */
    private static final int MARGIN = 2;
    private static final int ICON = 16;
    private static final int LINE = PixelFont.HEIGHT + 2;

    /**
     * The tinted columns of an archetype's region, from {@code first} to {@code last}.
     */
    private record Band(Archetype archetype, int first, int last) {
    }

    private final GamePixels canvas;
    private final SkillsComponent skills;
    private final Function<SkillNode, Optional<? extends TextureRegion>> icons;
    private final Set<SkillNode.Spot> taken;
    /**
     * Columns holding a skill of no archetype.
     */
    private final Set<Integer> spine;
    private final List<Band> bands;
    private final int firstCol, cols, rows;

    CellTreeLook(GamePixels canvas, SkillsComponent skills,
                 Function<SkillNode, Optional<? extends TextureRegion>> icons) {
        this.canvas = canvas;
        this.skills = skills;
        this.icons = icons;
        var nodes = skills.tree().nodes();
        taken = nodes.stream().map(SkillNode::spot).collect(Collectors.toSet());
        spine = nodes.stream().filter(n -> n.archetype() == null).map(n -> n.spot().col()).collect(Collectors.toSet());
        firstCol = taken.stream().mapToInt(SkillNode.Spot::col).min().orElse(0);
        cols = taken.stream().mapToInt(SkillNode.Spot::col).max().orElse(0) - firstCol + 1;
        rows = taken.stream().mapToInt(SkillNode.Spot::row).max().orElse(0) + 1;
        bands = skills.tree().archetypes().stream().map(this::band).toList();
    }

    /**
     * The columns an archetype has to itself; all of its columns if it has none, sharing each with the spine.
     */
    private Band band(Archetype archetype) {
        var all = skills.tree().nodes().stream().filter(n -> archetype.equals(n.archetype()))
            .map(n -> n.spot().col()).toList();
        var own = all.stream().filter(c -> !spine.contains(c)).toList();
        var columns = own.isEmpty() ? all : own;
        return new Band(archetype, columns.stream().min(Integer::compare).orElseThrow(),
            columns.stream().max(Integer::compare).orElseThrow());
    }

    @Override
    public void measure() {
    }

    @Override
    public int width() {
        return cols * COL_PITCH + 2 * MARGIN;
    }

    @Override
    public int height() {
        return rows * ROW_PITCH + 2 * MARGIN;
    }

    @Override
    public int headerHeight() {
        return bands.isEmpty() ? 0 : 2 * LINE + 1;
    }

    /**
     * Left edge of the column's cells within the tree.
     */
    private int colX(int col) {
        return MARGIN + (col - firstCol) * COL_PITCH;
    }

    @Override
    public int x(SkillNode node) {
        return colX(node.spot().col()) + (COL_PITCH - size(node)) / 2;
    }

    @Override
    public int y(SkillNode node) {
        return MARGIN + node.spot().row() * ROW_PITCH + (ROW_PITCH - size(node)) / 2;
    }

    @Override
    public int size(SkillNode node) {
        return SkillFrames.of(node.kind()).size();
    }

    @Override
    public void drawBehind(int left, int top) {
        for (var band : bands) {
            var tint = RoleLooks.tint(band.archetype().role());
            canvas.fill(tint, left + colX(band.first()), top - height(), (band.last() - band.first() + 1) * COL_PITCH,
                height());
            // Skills outside the band, in the spine's columns, tint their own cells.
            for (var node : skills.tree().nodes()) {
                int col = node.spot().col();
                if (band.archetype().equals(node.archetype()) && (col < band.first() || col > band.last()))
                    canvas.fill(tint, left + colX(col), top - MARGIN - (node.spot().row() + 1) * ROW_PITCH, COL_PITCH,
                        ROW_PITCH);
            }
        }
        // Gold lines last, so they show where they share a run with others.
        lines(left, top, false);
        lines(left, top, true);
        for (var node : skills.tree().nodes())
            for (var rival : skills.tree().rivals(node))
                // Each pair once.
                if (node.id().compareTo(rival.id()) < 0) line(left, top, node, rival, Palette.DENIED, true);
    }

    private void lines(int left, int top, boolean owned) {
        for (var node : skills.tree().nodes()) {
            var need = node.requires();
            for (var parent : need.parents())
                if (skills.has(parent) == owned)
                    line(left, top, parent, node, owned ? Palette.GOLD : Palette.LOCKED, need.anyOne());
        }
    }

    private void line(int left, int top, SkillNode from, SkillNode to, Color color, boolean dashed) {
        var points = LineRoute.between(from.spot(), to.spot(), taken);
        for (int i = 1; i < points.size(); i++) {
            var s = points.get(i - 1);
            var e = points.get(i);
            int x1 = screenX(left, s.x()), x2 = screenX(left, e.x());
            int y1 = screenY(top, s.y()), y2 = screenY(top, e.y());
            TreeLines.segment(canvas, color, Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1) + 1,
                Math.abs(y2 - y1) + 1, dashed);
        }
    }

    private int screenX(int left, int halfCells) {
        return left + MARGIN + COL_PITCH / 2 + (halfCells - 2 * firstCol) * COL_PITCH / 2;
    }

    private int screenY(int top, int halfCells) {
        return top - MARGIN - ROW_PITCH / 2 - halfCells * ROW_PITCH / 2;
    }

    @Override
    public void drawNode(SkillNode node, int x, int y, boolean hover) {
        var frame = SkillFrames.of(node.kind());
        int size = frame.size(), cut = frame.cut(), rim = frame.rim();
        boolean has = skills.has(node);
        var color = has ? Palette.GOLD : skills.canUnlock(node) ? Palette.READY : Palette.LOCKED;

        shape(hover ? Color.WHITE : Palette.OUTLINE, x - 1, y - 1, size + 2, cut);
        shape(color, x, y, size, cut);
        shape(Palette.BAR_BACK, x + rim, y + rim, size - 2 * rim, Math.max(0, cut - rim));
        if (frame.doubled()) {
            int in = rim + 1;
            shape(color, x + in, y + in, size - 2 * in, Math.max(0, cut - in));
            shape(Palette.BAR_BACK, x + in + 1, y + in + 1, size - 2 * in - 2, Math.max(0, cut - in - 1));
        }

        var icon = icons.apply(node);
        if (icon.isPresent())
            canvas.draw(icon.get(), x + (size - ICON) / 2f, y + (size - ICON) / 2f, ICON, ICON);
        else
            canvas.center(has ? Text.get(Txt.SKILLS_OK) : String.valueOf(node.cost()), x + size / 2,
                y + (size - PixelFont.HEIGHT) / 2, color == Palette.LOCKED ? Palette.DETAIL : color);
        if (skills.lockedBy(node).isPresent()) shape(Palette.SHADOW, x, y, size, cut);
    }

    private void shape(Color color, int x, int y, int size, int cut) {
        for (int row = 0; row < size; row++) {
            int inset = SkillFrames.Frame.inset(size, cut, row);
            canvas.fill(color, x + inset, y + row, size - 2 * inset, 1);
        }
    }

    @Override
    public void drawHeader(int left, int top) {
        for (var band : bands) {
            var archetype = band.archetype();
            int center = left + (colX(band.first()) + colX(band.last() + 1)) / 2;
            int counter = skills.counter(archetype);
            canvas.center(Text.get(Txt.SKILLS_ARCHETYPE, Text.archetype(archetype), counter), center,
                top - PixelFont.HEIGHT, Color.WHITE);
            skills.nextGate(archetype).ifPresent(gate -> canvas.center(Text.get(Txt.SKILLS_NEXT_GATE, gate), center,
                top - PixelFont.HEIGHT - LINE, Palette.DETAIL));
        }
    }

    @Override
    public List<ItemTooltip.Line> tooltip(SkillNode node) {
        var lines = new ArrayList<ItemTooltip.Line>();
        lines.add(new ItemTooltip.Line(Text.skill(node), skills.has(node) ? Palette.GOLD : Color.WHITE));
        skills.lockedBy(node).ifPresent(rival -> lines.add(
            new ItemTooltip.Line(Text.get(Txt.SKILLS_LOCKED_BY, Text.skill(rival)), Palette.DENIED)));
        return lines;
    }

    @Override
    public Color tooltipOutline() {
        return Palette.OUTLINE;
    }

    @Override
    public List<String> notes(SkillNode node) {
        if (skills.has(node) || skills.lockedBy(node).isPresent()) return List.of();
        return skills.tree().rivals(node).stream()
            .map(rival -> Text.get(Txt.SKILLS_LOCKS, Text.skill(rival))).toList();
    }
}
