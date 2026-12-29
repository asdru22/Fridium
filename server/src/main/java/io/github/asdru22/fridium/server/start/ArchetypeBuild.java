package io.github.asdru22.fridium.server.start;

import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.SkillKind;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The pure build of one archetype: the whole spine, the way to the archetype's final form with the skills its gate
 * still asks for, then more of its region while points last. A tree without the archetype, another hero's, gets no
 * skills and keeps every point.
 *
 * @param budget skill points the build may spend
 */
record ArchetypeBuild(Archetype archetype, int budget) implements SkillPick {
    @Override
    public List<SkillNode> from(SkillTree tree) {
        if (!tree.archetypes().contains(archetype)) return List.of();
        var spine = tree.nodes().stream().filter(n -> n.archetype() == null).toList();
        var region = tree.nodes().stream().filter(n -> archetype.equals(n.archetype())).toList();
        var last = region.stream().filter(n -> n.kind() == SkillKind.FINAL_FORM).findFirst().orElseThrow();
        var picked = new LinkedHashSet<SkillNode>();
        unlock(tree, picked, spine, budget);

        var path = new LinkedHashSet<SkillNode>();
        addAbove(last, path);
        unlock(tree, picked, region.stream().filter(path::contains).toList(), budget);
        // The gate counts skills off the path too.
        while (!tree.open(last, picked))
            picked.add(region.stream().filter(n -> n != last && !picked.contains(n) && tree.open(n, picked))
                .findFirst().orElseThrow(() -> new IllegalStateException(last.id() + " cannot be opened")));
        picked.add(last);
        if (cost(picked) > budget)
            throw new IllegalStateException(last.id() + " does not fit in " + budget + " points");

        unlock(tree, picked, region, budget);
        return List.copyOf(picked);
    }

    @Override
    public int pointsLeft(SkillTree tree, int points) {
        return points - cost(from(tree));
    }

    /**
     * Adds each of {@code candidates} that is open and still within {@code budget}, in order, again until none is added.
     */
    private static void unlock(SkillTree tree, Set<SkillNode> picked, List<SkillNode> candidates, int budget) {
        var left = new ArrayList<>(candidates);
        boolean progress = true;
        while (progress) {
            progress = false;
            for (var it = left.iterator(); it.hasNext(); ) {
                var node = it.next();
                if (picked.contains(node) || !tree.open(node, picked) || cost(picked) + node.cost() > budget) continue;
                picked.add(node);
                it.remove();
                progress = true;
            }
        }
    }

    /**
     * Adds every skill {@code node} hangs below, however far up.
     */
    private static void addAbove(SkillNode node, Set<SkillNode> above) {
        for (var parent : node.requires().parents())
            if (above.add(parent)) addAbove(parent, above);
    }

    private static int cost(Collection<SkillNode> nodes) {
        return nodes.stream().mapToInt(SkillNode::cost).sum();
    }
}
