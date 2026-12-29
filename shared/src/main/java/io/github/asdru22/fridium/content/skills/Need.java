package io.github.asdru22.fridium.content.skills;

import java.util.Collection;
import java.util.List;

/**
 * What a {@link SkillNode} needs unlocked first: {@link #all all} of its parents, {@link #any any one} of them, or
 * {@link #none nothing}. {@code any} lets two branches that exclude each other (see {@link SkillTree#rivals}) lead into
 * one shared skill.
 */
public record Need(Kind kind, List<SkillNode> parents) {
    /**
     * How the parents combine.
     */
    public enum Kind {
        ALL {
            @Override
            boolean met(List<SkillNode> parents, Collection<SkillNode> unlocked) {
                return unlocked.containsAll(parents);
            }
        },
        ANY {
            @Override
            boolean met(List<SkillNode> parents, Collection<SkillNode> unlocked) {
                return parents.stream().anyMatch(unlocked::contains);
            }
        };

        abstract boolean met(List<SkillNode> parents, Collection<SkillNode> unlocked);
    }

    public Need {
        parents = List.copyOf(parents);
        if (kind == Kind.ANY && parents.isEmpty()) throw new IllegalArgumentException("Need.any of nothing");
    }

    public static Need all(SkillNode... parents) {
        return new Need(Kind.ALL, List.of(parents));
    }

    /**
     * @throws IllegalArgumentException for no parents: such a need could never be met
     */
    public static Need any(SkillNode... parents) {
        return new Need(Kind.ANY, List.of(parents));
    }

    public static Need none() {
        return all();
    }

    /**
     * Whether {@code unlocked} holds what this needs.
     */
    public boolean met(Collection<SkillNode> unlocked) {
        return kind.met(parents, unlocked);
    }

    /**
     * Whether one parent is enough; the skill tree screen draws such lines dashed.
     */
    public boolean anyOne() {
        return kind == Kind.ANY;
    }
}
