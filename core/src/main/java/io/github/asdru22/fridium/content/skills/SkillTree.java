package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.net.HeroClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The skills one kind of hero can unlock, by id, in the order they were listed.
 */
public final class SkillTree {
    private final HeroClass hero;
    private final Map<String, SkillNode> nodes = new LinkedHashMap<>();

    private SkillTree(HeroClass hero) {
        this.hero = hero;
    }

    /**
     * The tree of {@code hero}, holding {@code skills}. Each skill's requirements must be listed before it, which also
     * rules out cycles. Registers itself in {@link SkillTrees}, so only call it for a hero's {@code TREE} constant, in
     * a class listed there.
     */
    static SkillTree of(HeroClass hero, SkillNode... skills) {
        var tree = new SkillTree(hero);
        for (var s : skills) {
            for (var r : s.requires()) {
                if (tree.nodes.get(r.id()) != r)
                    throw new IllegalArgumentException(s.id() + " requires " + r.id() + ", which is not listed before it");
            }
            if (tree.nodes.put(s.id(), s) != null) throw new IllegalArgumentException("Duplicate skill " + s.id());
        }
        return SkillTrees.REGISTRY.register(tree);
    }

    /**
     * The hero this tree belongs to.
     */
    public HeroClass hero() {
        return hero;
    }

    /**
     * The skill with that id, or null; for ids that came over the network, since code names skills by constant.
     */
    public SkillNode get(String id) {
        return nodes.get(id);
    }

    public Collection<SkillNode> nodes() {
        return nodes.values();
    }

    /**
     * Where a skill sits when the tree is drawn: its column is its depth below the roots, its row its place among the
     * skills of that column, in listing order.
     */
    public record Cell(SkillNode node, int col, int row) {
    }

    /**
     * A cell for every skill, in listing order.
     */
    public List<Cell> layout() {
        var depth = new HashMap<String, Integer>();
        var rows = new HashMap<Integer, Integer>();
        var cells = new ArrayList<Cell>();
        for (var n : nodes.values()) {
            int d = 0;
            for (var r : n.requires()) d = Math.max(d, depth.get(r.id()) + 1);
            depth.put(n.id(), d);
            cells.add(new Cell(n, d, rows.merge(d, 1, Integer::sum) - 1));
        }
        return cells;
    }
}
