package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * Which skills a new hero has already unlocked: {@link #NONE}, {@link #ALL} it can hold of its class's tree, or those
 * {@link #of listed}. Only the last is bound to one class.
 */
public interface SkillPick {
    SkillPick NONE = tree -> List.of();
    /**
     * Every skill a hero can hold at once, points aside: in listing order, each skill the tree has
     * {@link SkillTree#open open}, so the first of each set of {@link SkillTree#rivals rivals}. Again until none is
     * added, since a gate may be opened by skills listed after it.
     */
    SkillPick ALL = tree -> {
        var picked = new LinkedHashSet<SkillNode>();
        int before;
        do {
            before = picked.size();
            for (var node : tree.nodes())
                if (!picked.contains(node) && tree.open(node, picked)) picked.add(node);
        } while (picked.size() > before);
        return List.copyOf(picked);
    };

    static SkillPick of(SkillNode... nodes) {
        var listed = List.of(nodes);
        return tree -> listed;
    }

    /**
     * The picked skills of a hero whose tree is {@code tree}, in an order they can be unlocked in.
     */
    List<SkillNode> from(SkillTree tree);
}
