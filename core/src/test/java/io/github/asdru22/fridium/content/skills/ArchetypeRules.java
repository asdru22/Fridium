package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.progression.LevelCurve;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * What {@code docs/skill-tree-design.md} asks of a tree with archetypes, checked over one {@link SkillTree}: each thing
 * it breaks is one line of {@link #shape}, {@link #content} or {@link #builds}.
 */
final class ArchetypeRules {
    /**
     * Skill points of a hero at the level cap: one per level.
     */
    static final int BUDGET = SkillTrees.START_POINTS + LevelCurve.MAX_LEVEL;

    /**
     * A legal choice of skills of one region, with the spine skills it cannot do without.
     */
    private record Part(Set<SkillNode> own, Set<SkillNode> spine) {
    }

    private final SkillTree tree;
    private final int budget;
    private final List<SkillNode> spine;
    private final List<SkillNode> abilities;

    /**
     * @param budget skill points a build may spend, {@link #BUDGET} for a real hero
     */
    ArchetypeRules(SkillTree tree, int budget) {
        this.tree = tree;
        this.budget = budget;
        this.spine = tree.nodes().stream().filter(n -> n.archetype() == null).toList();
        this.abilities = tree.nodes().stream().filter(n -> n.kind() == SkillKind.ABILITY).toList();
    }

    /**
     * Where the nodes sit and how they are joined.
     */
    List<String> shape() {
        var broken = new ArrayList<String>();
        var cells = new HashSet<SkillNode.Spot>();
        for (var n : tree.nodes()) {
            if (!cells.add(n.spot())) broken.add(n.id() + " shares a cell");
            if (n.touches() != null && n.spot().row() < n.touches().spot().row())
                broken.add(n.id() + " is above its ability " + n.touches().id());
            for (var p : n.requires().parents())
                if (p.archetype() != null && !p.archetype().equals(n.archetype()))
                    broken.add(n.id() + " hangs below another region's " + p.id());
            for (var r : tree.rivals(n))
                if (n.kind().change() && r.kind().change()
                    && (n.spot().row() != r.spot().row() || Math.abs(n.spot().col() - r.spot().col()) != 1))
                    broken.add("rivals " + n.id() + " and " + r.id() + " are not side by side");
        }
        for (var a : tree.archetypes()) {
            long entries = region(a).stream()
                .filter(n -> n.requires().parents().stream().anyMatch(p -> p.archetype() == null)
                    || n.requires().parents().isEmpty())
                .count();
            if (entries != 1) broken.add(a.id() + " is entered from the spine " + entries + " times");
        }
        return broken;
    }

    /**
     * What the spine and each archetype hold.
     */
    List<String> content() {
        var broken = new ArrayList<String>();
        var roots = tree.nodes().stream().filter(n -> n.requires().parents().isEmpty()).toList();
        if (roots.size() != 1 || roots.getFirst().kind() != SkillKind.ABILITY)
            broken.add("the tree needs one root, an ability");
        if (abilities.size() != 4 || abilities.stream().map(SkillNode::combo).distinct().count() != 4
            || abilities.stream().anyMatch(a -> a.archetype() != null))
            broken.add("the spine needs four abilities with four combos");

        var archetypes = tree.archetypes();
        if (archetypes.size() != 3 || archetypes.stream().map(Archetype::role).distinct().count() != 3)
            broken.add("there must be three archetypes, one per role");
        var signatures = new HashSet<SkillNode>();
        for (var a : archetypes) {
            var milestones = ofKind(a, SkillKind.MILESTONE);
            var finals = ofKind(a, SkillKind.FINAL_FORM);
            if (milestones.size() != 1 || finals.size() != 1) {
                broken.add(a.id() + " needs one milestone and one final form");
                continue;
            }
            var last = finals.getFirst();
            var signature = last.touches();
            if (signature == null || milestones.getFirst().touches() != signature) {
                broken.add(a.id() + " needs its milestone and final form on one ability");
                continue;
            }
            if (!signatures.add(signature)) broken.add(a.id() + " shares its signature ability " + signature.id());

            var changes = ofKind(a, SkillKind.CHANGE);
            var own = changes.stream().filter(c -> c.touches() == signature).toList();
            if (own.size() != 1) broken.add(a.id() + " needs one change on " + signature.id());
            else
                for (var big : List.of(milestones.getFirst(), last))
                    if (!above(big).contains(own.getFirst()))
                        broken.add(big.id() + " does not build on " + own.getFirst().id());
            if (changes.size() - own.size() > 1) broken.add(a.id() + " has more than one extra change");

            for (var n : above(last))
                if (a.equals(n.archetype()) && n.touches() != null && n.touches() != signature)
                    broken.add(n.id() + " is on the way to " + last.id() + " but touches " + n.touches().id());
        }
        for (var ability : abilities)
            if (tree.nodes().stream().filter(n -> n.kind().change() && n.touches() == ability).count() > 2)
                broken.add(ability.id() + " has more than two changes");
        for (var n : tree.nodes())
            if (n.kind() == SkillKind.VERSION
                && above(n).stream().noneMatch(p -> p.kind().change() && p.touches() == n.touches()))
                broken.add(n.id() + " does not come after a change of its ability");
        return broken;
    }

    /**
     * What a hero can and cannot buy with the budget.
     */
    List<String> builds() {
        var broken = new ArrayList<String>();
        var archetypes = tree.archetypes();
        var parts = archetypes.stream().map(this::parts).toList();
        var finals = archetypes.stream().flatMap(a -> ofKind(a, SkillKind.FINAL_FORM).stream()).toList();
        var finishing = new ArrayList<Part>();
        for (var region : parts)
            for (var p : region)
                if (!disjoint(p.own, finals)) finishing.add(p);

        for (var last : finals) {
            var with = finishing.stream().filter(p -> p.own.contains(last)).toList();
            if (with.stream().noneMatch(p -> cost(union(p.spine, closure(abilities)), p.own) <= budget))
                broken.add(last.id() + " cannot be reached with all four abilities");
            for (var skipped : abilities) {
                if (skipped.requires().parents().isEmpty() || skipped == last.touches()) continue;
                if (with.stream().noneMatch(p -> !p.spine.contains(skipped) && cost(p.spine, p.own) <= budget))
                    broken.add(last.id() + " cannot be reached without " + skipped.id());
            }
        }
        for (var skipped : abilities) {
            if (skipped.requires().parents().isEmpty()) continue;
            for (var other : abilities)
                if (other != skipped && closure(List.of(other)).contains(skipped))
                    broken.add(other.id() + " cannot be bought without " + skipped.id());
        }

        for (int i = 0; i < archetypes.size(); i++)
            for (int j = i + 1; j < archetypes.size(); j++) {
                var one = archetypes.get(i);
                var two = archetypes.get(j);
                if (fit(holding(parts.get(i), one, SkillKind.FINAL_FORM), holding(parts.get(j), two, SkillKind.FINAL_FORM)))
                    broken.add(one.id() + " and " + two.id() + " final forms fit in one build");
                if (!fit(holding(parts.get(i), one, SkillKind.MILESTONE), holding(parts.get(j), two, SkillKind.MILESTONE)))
                    broken.add(one.id() + " and " + two.id() + " milestones do not fit in one build");
            }

        for (var n : tree.nodes()) {
            // A spine node is one more thing the spine holds; a region node may come with its own region's part.
            boolean fits = n.archetype() == null
                ? finishing.stream().anyMatch(p -> cost(union(p.spine, closure(List.of(n))), p.own) <= budget)
                : finishing.stream().anyMatch(p -> p.own.contains(n) && cost(p.spine, p.own) <= budget)
                    || fit(finishing.stream().filter(p -> p.own.stream().noneMatch(o -> o.archetype().equals(n.archetype()))).toList(),
                    parts.get(archetypes.indexOf(n.archetype())).stream().filter(p -> p.own.contains(n)).toList());
            if (!fits) broken.add(n.id() + " is in no build that reaches a final form");
        }
        return broken;
    }

    /**
     * Every legal choice of {@code archetype}'s skills; a region is small enough to list them all.
     */
    private List<Part> parts(Archetype archetype) {
        var region = region(archetype);
        var parts = new ArrayList<Part>();
        for (int mask = 1; mask < 1 << region.size(); mask++) {
            var own = new LinkedHashSet<SkillNode>();
            for (int i = 0; i < region.size(); i++) if ((mask & 1 << i) != 0) own.add(region.get(i));
            var needed = new ArrayList<SkillNode>();
            for (var n : own) {
                n.requires().parents().stream().filter(p -> p.archetype() == null).forEach(needed::add);
                if (n.touches() != null) needed.add(n.touches());
            }
            var base = closure(needed);
            if (unlockable(own, base)) parts.add(new Part(own, base));
        }
        return parts;
    }

    /**
     * Whether some order unlocks all of {@code own} on top of {@code base}, as {@link SkillTree#open} has it.
     */
    private boolean unlockable(Set<SkillNode> own, Set<SkillNode> base) {
        var owned = new LinkedHashSet<>(base);
        var left = new ArrayList<>(own);
        boolean progress = true;
        while (progress) {
            progress = false;
            for (var it = left.iterator(); it.hasNext(); ) {
                var n = it.next();
                if (!tree.open(n, owned)) continue;
                owned.add(n);
                it.remove();
                progress = true;
            }
        }
        return left.isEmpty();
    }

    /**
     * Whether some part of {@code one} and some part of {@code two}, of another region, make a build.
     */
    private boolean fit(List<Part> one, List<Part> two) {
        for (var a : one)
            for (var b : two)
                if (cost(union(a.spine, b.spine), union(a.own, b.own)) <= budget
                    && a.own.stream().allMatch(n -> disjoint(b.own, tree.rivals(n))))
                    return true;
        return false;
    }

    private List<Part> holding(List<Part> parts, Archetype archetype, SkillKind kind) {
        var wanted = ofKind(archetype, kind);
        return parts.stream().filter(p -> !disjoint(p.own, wanted)).toList();
    }

    private List<SkillNode> region(Archetype archetype) {
        return tree.nodes().stream().filter(n -> archetype.equals(n.archetype())).toList();
    }

    private List<SkillNode> ofKind(Archetype archetype, SkillKind kind) {
        return region(archetype).stream().filter(n -> n.kind() == kind).toList();
    }

    /**
     * {@code nodes} and everything that must be unlocked before them.
     */
    private static Set<SkillNode> closure(Collection<SkillNode> nodes) {
        var all = new LinkedHashSet<SkillNode>();
        for (var n : nodes) {
            all.add(n);
            all.addAll(above(n));
        }
        return all;
    }

    /**
     * Everything that must be unlocked before {@code node}.
     */
    private static Set<SkillNode> above(SkillNode node) {
        return closure(Stream.concat(node.requires().parents().stream(), Stream.ofNullable(node.touches()))
            .filter(Objects::nonNull).toList());
    }

    private static int cost(Set<SkillNode> one, Set<SkillNode> two) {
        return union(one, two).stream().mapToInt(SkillNode::cost).sum();
    }

    private static Set<SkillNode> union(Set<SkillNode> one, Set<SkillNode> two) {
        var union = new LinkedHashSet<>(one);
        union.addAll(two);
        return union;
    }

    private static boolean disjoint(Set<SkillNode> set, Collection<SkillNode> other) {
        return other.stream().noneMatch(set::contains);
    }
}
