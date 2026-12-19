package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.net.HeroClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The skills one kind of hero can unlock, by id, in the order they were listed. What the skills do not declare, the
 * tree derives from them: each skill's {@link #children} from the others' needs, and its {@link #rivals} from combos.
 */
public final class SkillTree {
    private final HeroClass hero;
    private final Map<String, SkillNode> nodes = new LinkedHashMap<>();
    private final Map<SkillNode, List<SkillNode>> children = new HashMap<>();
    private final Map<SkillNode, List<SkillNode>> rivals = new HashMap<>();

    private SkillTree(HeroClass hero) {
        this.hero = hero;
    }

    /**
     * The tree of {@code hero}, holding {@code skills}. Each skill's requirements must be listed before it, which also
     * rules out cycles. Registers itself in {@link SkillTrees}, so only call it for a hero's {@code TREE} constant, in
     * a class of this package.
     */
    static SkillTree of(HeroClass hero, SkillNode... skills) {
        return SkillTrees.REGISTRY.register(build(hero, skills));
    }

    /**
     * {@link #of} without registering, for trees made in tests.
     *
     * @throws IllegalArgumentException for a skill listed before what it requires, a duplicate id, or a skill that
     *                                  could never be unlocked because everything that could lead to it needs rivals
     */
    static SkillTree build(HeroClass hero, SkillNode... skills) {
        var tree = new SkillTree(hero);
        for (var s : skills) {
            for (var r : s.requires().parents()) {
                if (tree.nodes.get(r.id()) != r)
                    throw new IllegalArgumentException(s.id() + " requires " + r.id() + ", which is not listed before it");
            }
            if (tree.nodes.put(s.id(), s) != null) throw new IllegalArgumentException("Duplicate skill " + s.id());
        }
        for (var s : skills) {
            for (var r : s.requires().parents()) tree.children.computeIfAbsent(r, k -> new ArrayList<>()).add(s);
            if (s.combo() == null) continue;
            for (var o : skills)
                if (o != s && s.combo().equals(o.combo())) tree.rivals.computeIfAbsent(s, k -> new ArrayList<>()).add(o);
        }
        tree.checkReachable();
        return tree;
    }

    /**
     * Refuses a skill no hero could unlock: one whose every way in forces two rivals to be unlocked together, such as
     * {@code Need.all} over two skills with the same combo. A skill's forced set is what must be unlocked with it: itself,
     * plus all of an {@code all} need's parents and their forced sets, or, for an {@code any} need, what every parent
     * that leads to it without rivals forces in common.
     */
    private void checkReachable() {
        var forced = new HashMap<SkillNode, Set<SkillNode>>();
        for (var s : nodes.values()) {
            Set<SkillNode> set = null;
            if (s.requires().anyOne()) {
                for (var p : s.requires().parents()) {
                    var option = new HashSet<>(forced.get(p));
                    option.add(s);
                    if (holdsRivals(option)) continue;
                    if (set == null) set = option;
                    else set.retainAll(option);
                }
            } else {
                set = new HashSet<>();
                set.add(s);
                for (var p : s.requires().parents()) set.addAll(forced.get(p));
                if (holdsRivals(set)) set = null;
            }
            if (set == null) throw new IllegalArgumentException(s.id() + " could never be unlocked: it needs rivals");
            forced.put(s, set);
        }
    }

    private boolean holdsRivals(Set<SkillNode> set) {
        for (var n : set)
            for (var r : rivals(n))
                if (set.contains(r)) return true;
        return false;
    }

    /**
     * The hero this tree belongs to.
     */
    public HeroClass hero() {
        return hero;
    }

    /**
     * The skill with that id, if this tree has it; for ids that came over the network, since code names skills by
     * constant.
     */
    public Optional<SkillNode> get(String id) {
        return Optional.ofNullable(nodes.get(id));
    }

    /**
     * {@link #get} for an id that must be in this tree, such as one read from a save.
     *
     * @throws IllegalArgumentException for an id the tree does not have
     */
    public SkillNode require(String id) {
        return get(id).orElseThrow(() -> new IllegalArgumentException(hero + " has no skill " + id));
    }

    /**
     * Whether {@code node} itself is in this tree, not just a skill of the same id from another.
     */
    public boolean contains(SkillNode node) {
        return nodes.get(node.id()) == node;
    }

    public Collection<SkillNode> nodes() {
        return nodes.values();
    }

    /**
     * The skills that name {@code node} in what they require, in listing order.
     */
    public List<SkillNode> children(SkillNode node) {
        return List.copyOf(children.getOrDefault(node, List.of()));
    }

    /**
     * The other ability skills cast with the same combo as {@code node}: a hero can hold only one of them, since a
     * combo casts one ability. Empty for a skill that is not an ability.
     */
    public List<SkillNode> rivals(SkillNode node) {
        return List.copyOf(rivals.getOrDefault(Objects.requireNonNull(node), List.of()));
    }

    /**
     * Where a skill sits when the tree is drawn: its row is its depth below the roots, its column its place among the
     * skills of that row, in listing order.
     */
    public record Cell(SkillNode node, int col, int row) {
    }

    /**
     * A cell for every skill, in listing order.
     */
    public List<Cell> layout() {
        var depth = new HashMap<String, Integer>();
        var cols = new HashMap<Integer, Integer>();
        var cells = new ArrayList<Cell>();
        for (var n : nodes.values()) {
            int d = 0;
            for (var r : n.requires().parents()) d = Math.max(d, depth.get(r.id()) + 1);
            depth.put(n.id(), d);
            cells.add(new Cell(n, cols.merge(d, 1, Integer::sum) - 1, d));
        }
        return cells;
    }
}
