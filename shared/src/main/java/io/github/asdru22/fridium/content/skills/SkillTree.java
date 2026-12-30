package io.github.asdru22.fridium.content.skills;



import io.github.asdru22.fridium.progression.HeroClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The skills one kind of hero can unlock, by id, in the order they were listed. What the skills do not declare, the
 * tree derives from them: each skill's {@link #children} from the others' needs, and its {@link #rivals} from combos.
 * What may be unlocked is decided here alone, by {@link #open}; only skill points are the hero's own matter.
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
     * @throws IllegalArgumentException for a skill listed before what it requires or touches, a duplicate id, a skill
     *                                  that could never be unlocked because everything that could lead to it needs
     *                                  rivals, or a tree where only some skills have a cell
     */
    static SkillTree build(HeroClass hero, SkillNode... skills) {
        var tree = new SkillTree(hero);
        for (var s : skills) {
            for (var r : s.requires().parents()) tree.checkListed(s, r);
            if (s.touches() != null) tree.checkListed(s, s.touches());
            if ((s.spot() == null) != (skills[0].spot() == null))
                throw new IllegalArgumentException("Only one of " + s.id() + " and " + skills[0].id() + " has a cell");
            if (tree.nodes.put(s.id(), s) != null) throw new IllegalArgumentException("Duplicate skill " + s.id());
        }
        for (var s : skills)
            for (var r : s.requires().parents()) tree.children.computeIfAbsent(r, k -> new ArrayList<>()).add(s);
        tree.findRivals();
        return tree;
    }

    private void checkListed(SkillNode skill, SkillNode needed) {
        if (nodes.get(needed.id()) != needed)
            throw new IllegalArgumentException(skill.id() + " requires " + needed.id() + ", which is not listed before it");
    }

    /**
     * Fills {@link #rivals}, and refuses a skill no hero could unlock: one whose every way in forces two rivals to be
     * unlocked together, such as {@code Need.all} over two skills with the same combo.
     * <p>
     * Both go by a skill's forced set, what must be unlocked with it: itself, plus what every {@link #ways way in}
     * without rivals forces in common. Skills are taken in listing order, so all a skill needs is settled before it, and
     * no earlier skill can need it.
     */
    private void findRivals() {
        // Linked, so rivals come in listing order.
        var forced = new LinkedHashMap<SkillNode, Set<SkillNode>>();
        for (var s : nodes.values()) {
            var ways = ways(s, forced);
            if (s.combo() != null) {
                var needed = common(ways);
                for (var o : forced.keySet().stream().filter(o -> s.combo().equals(o.combo())).toList()) {
                    if (needed.contains(o)) continue;
                    rivals.computeIfAbsent(s, k -> new ArrayList<>()).add(o);
                    rivals.computeIfAbsent(o, k -> new ArrayList<>()).add(s);
                }
            }
            var open = ways.stream().filter(way -> !holdsRivals(way)).toList();
            if (open.isEmpty()) throw new IllegalArgumentException(s.id() + " could never be unlocked: it needs rivals");
            forced.put(s, common(open));
        }
    }

    /**
     * Each way to unlock {@code skill}, as everything unlocked along it: one for an {@code all} need, one per parent
     * for an {@code any} need. The ability it touches is part of every way.
     */
    private static List<Set<SkillNode>> ways(SkillNode skill, Map<SkillNode, Set<SkillNode>> forced) {
        var always = new HashSet<SkillNode>();
        always.add(skill);
        if (skill.touches() != null) always.addAll(forced.get(skill.touches()));
        var parents = skill.requires().parents();
        if (!skill.requires().anyOne()) {
            for (var p : parents) always.addAll(forced.get(p));
            return List.of(always);
        }
        var ways = new ArrayList<Set<SkillNode>>();
        for (var p : parents) {
            var way = new HashSet<>(always);
            way.addAll(forced.get(p));
            ways.add(way);
        }
        return ways;
    }

    /**
     * The skills in every one of {@code ways}, of which there is at least one.
     */
    private static Set<SkillNode> common(List<Set<SkillNode>> ways) {
        var common = new HashSet<>(ways.getFirst());
        for (var way : ways) common.retainAll(way);
        return common;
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
     * The other skills that bind the same combo as {@code node}, where neither needs the other: a hero can hold only
     * one of them, since a combo casts one ability. A change needs the ability it changes, so those two are no rivals:
     * the change binds the combo over it. Empty for a skill that binds no combo.
     */
    public List<SkillNode> rivals(SkillNode node) {
        return List.copyOf(rivals.getOrDefault(Objects.requireNonNull(node), List.of()));
    }

    /**
     * The rival of {@code node} among {@code owned}, which keeps it from ever being unlocked, if any.
     */
    public Optional<SkillNode> lockedBy(SkillNode node, Collection<SkillNode> owned) {
        return rivals(node).stream().filter(owned::contains).findFirst();
    }

    /**
     * Whether a hero with the skills {@code owned} may unlock {@code node}, another skill of this tree, skill points
     * aside.
     */
    public boolean open(SkillNode node, Collection<SkillNode> owned) {
        return shut(node, owned).isEmpty();
    }

    /**
     * What keeps a hero with the skills {@code owned} from unlocking {@code node}, empty if it is {@link #open}: a
     * rival first, as only a reset undoes that, then a missing parent, a missing ability, and the gate.
     */
    public Optional<Shut> shut(SkillNode node, Collection<SkillNode> owned) {
        var rival = lockedBy(node, owned);
        if (rival.isPresent()) return Optional.of(new Shut.Rival(rival.get()));
        var need = node.requires();
        if (!need.met(owned))
            return Optional.of(new Shut.Needs(need.parents().stream().filter(p -> !owned.contains(p)).toList(), need.anyOne()));
        if (node.touches() != null && !owned.contains(node.touches()))
            return Optional.of(new Shut.Ability(node.touches()));
        int gate = gate(node);
        if (gate == 0) return Optional.empty();
        int counter = counter(node.archetype(), owned);
        return counter >= gate ? Optional.empty() : Optional.of(new Shut.Gate(node.archetype(), counter, gate));
    }

    /**
     * How many skills of its archetype must be owned before {@code node} opens; 0 for no gate.
     */
    public int gate(SkillNode node) {
        return node.kind().gate();
    }

    /**
     * How many of {@code owned} belong to {@code archetype}, whatever their kind.
     */
    public int counter(Archetype archetype, Collection<SkillNode> owned) {
        return (int) owned.stream().filter(n -> archetype.equals(n.archetype())).count();
    }

    /**
     * The archetypes its skills belong to, in listing order; empty for a tree without them.
     */
    public List<Archetype> archetypes() {
        return nodes.values().stream().map(SkillNode::archetype).filter(Objects::nonNull).distinct().toList();
    }

    /**
     * The fewest skills of {@code archetype} that opens a gated skill of it still shut to a hero with the skills
     * {@code owned}; empty if no gate is left.
     */
    public OptionalInt nextGate(Archetype archetype, Collection<SkillNode> owned) {
        int counter = counter(archetype, owned);
        return nodes.values().stream().filter(n -> archetype.equals(n.archetype()) && !owned.contains(n))
            .mapToInt(this::gate).filter(gate -> gate > counter).min();
    }

    /**
     * Whether its skills have cells of their own, which all of them or none do.
     */
    public boolean placed() {
        return nodes.values().stream().anyMatch(n -> n.spot() != null);
    }

    /**
     * Where a skill sits when the tree is drawn: the cell it was given, or, in a tree whose skills have none, the row
     * of its depth below the roots and the column of its place among the skills of that row, in listing order.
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
            if (n.spot() != null) {
                cells.add(new Cell(n, n.spot().col(), n.spot().row()));
                continue;
            }
            int d = 0;
            for (var r : n.requires().parents()) d = Math.max(d, depth.get(r.id()) + 1);
            depth.put(n.id(), d);
            cells.add(new Cell(n, cols.merge(d, 1, Integer::sum) - 1, d));
        }
        return cells;
    }
}
