package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.List;

/**
 * Which skills a new hero has already unlocked: {@link #NONE}, {@link #ALL} of its class's tree, or those
 * {@link #of listed}. Only the last is bound to one class.
 */
public interface SkillPick {
    SkillPick NONE = tree -> List.of();
    SkillPick ALL = tree -> List.copyOf(tree.nodes());

    static SkillPick of(SkillNode... nodes) {
        var listed = List.of(nodes);
        return tree -> listed;
    }

    /**
     * The picked skills of a hero whose tree is {@code tree}, in any order.
     */
    List<SkillNode> from(SkillTree tree);
}
