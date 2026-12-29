package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.content.skills.SkillNode.Spot;

import java.util.List;
import java.util.Set;

/**
 * Where a line runs from one cell of a drawn skill tree to another without crossing a third skill, so it never looks
 * joined to one it is not.
 */
final class LineRoute {
    /**
     * A corner of a line, in half cells: a skill at column {@code c}, row {@code r} is at {@code 2c, 2r}.
     */
    record Point(int x, int y) {
    }

    private LineRoute() {
    }

    /**
     * The corners of the line, ends included, never {@code from} and {@code to} being the same cell: straight if they
     * share a row or column, else out of the side of {@code from} and down onto {@code to}, else down first and across
     * just above {@code to}. Where each of those crosses a skill in {@code taken}, it runs between two columns.
     */
    static List<Point> between(Spot from, Spot to, Set<Spot> taken) {
        var a = new Point(2 * from.col(), 2 * from.row());
        var b = new Point(2 * to.col(), 2 * to.row());
        if ((a.x == b.x || a.y == b.y) && clear(List.of(a, b), taken)) return List.of(a, b);
        if (a.x != b.x && a.y != b.y) {
            var side = List.of(a, new Point(b.x, a.y), b);
            if (clear(side, taken)) return side;
            var down = List.of(a, new Point(a.x, b.y - 1), new Point(b.x, b.y - 1), b);
            if (clear(down, taken)) return down;
        }
        // Half a row and half a column hold no skills, so this one always passes.
        int gutter = b.x + (a.x < b.x ? -1 : 1);
        int under = a.y + 1, over = b.y - 1;
        return List.of(a, new Point(a.x, under), new Point(gutter, under), new Point(gutter, over),
            new Point(b.x, over), b);
    }

    /**
     * Whether no run of the line passes over a taken cell other than its two ends.
     */
    private static boolean clear(List<Point> line, Set<Spot> taken) {
        var first = line.getFirst();
        var last = line.getLast();
        for (var spot : taken) {
            int x = 2 * spot.col(), y = 2 * spot.row();
            var p = new Point(x, y);
            if (p.equals(first) || p.equals(last)) continue;
            for (int i = 1; i < line.size(); i++) {
                Point s = line.get(i - 1), e = line.get(i);
                if (x >= Math.min(s.x, e.x) && x <= Math.max(s.x, e.x)
                    && y >= Math.min(s.y, e.y) && y <= Math.max(s.y, e.y)) return false;
            }
        }
        return true;
    }
}
