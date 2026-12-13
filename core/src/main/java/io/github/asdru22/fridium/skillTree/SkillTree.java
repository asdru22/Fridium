package io.github.asdru22.fridium.skillTree;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The skills one kind of hero can unlock, by id, in the order they were listed.
 */
public final class SkillTree {
    private final Map<String, SkillNode> nodes = new LinkedHashMap<>();

    /**
     * A tree of {@code skills}. Each skill's requirements must be listed before it, which also rules out cycles.
     */
    public static SkillTree of(SkillNode... skills) {
        var tree = new SkillTree();
        for (var s : skills) {
            for (var r : s.requires()) {
                if (!tree.nodes.containsKey(r))
                    throw new IllegalArgumentException(s.id() + " requires " + r + ", which is not listed before it");
            }
            if (tree.nodes.put(s.id(), s) != null) throw new IllegalArgumentException("Duplicate skill " + s.id());
        }
        return tree;
    }

    /**
     * The skill with that id, or null.
     */
    public SkillNode get(String id) {
        return nodes.get(id);
    }

    public Collection<SkillNode> nodes() {
        return nodes.values();
    }
}
