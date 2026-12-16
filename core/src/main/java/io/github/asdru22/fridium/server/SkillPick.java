package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.ArrayList;
import java.util.List;

/**
 * Which skills a new hero has already unlocked: {@link #NONE}, {@link #ALL} it can hold of its class's tree, or those
 * {@link #of listed}. Only the last is bound to one class.
 */
public interface SkillPick {
    SkillPick NONE = tree -> List.of();
    /**
     * Every skill a hero can hold at once: in listing order, each skill whose needs are met so far and whose
     * {@link SkillTree#rivals rivals} were not picked before it.
     */
    SkillPick ALL = tree -> {
        var picked = new ArrayList<SkillNode>();
        for (var node : tree.nodes())
            if (node.requires().met(picked) && tree.rivals(node).stream().noneMatch(picked::contains)) picked.add(node);
        return List.copyOf(picked);
    };

    static SkillPick of(SkillNode... nodes) {
        var listed = List.of(nodes);
        return tree -> listed;
    }

    /**
     * The picked skills of a hero whose tree is {@code tree}, in any order.
     */
    List<SkillNode> from(SkillTree tree);
}
