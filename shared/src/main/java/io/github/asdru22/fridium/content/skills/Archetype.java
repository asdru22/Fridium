package io.github.asdru22.fridium.content.skills;

/**
 * A play style of one hero: the region of its {@link SkillTree} a {@link SkillNode} belongs to. A build is never told
 * which one it is; the tree only {@link SkillTree#counter counts} the skills it owns of each. Its name is the bundle's
 * {@code archetype.<id>.name}.
 */
public record Archetype(String id, Role role) {
    /**
     * What a play style does for the party. Chosen for each hero, and several of its archetypes may share one: all three
     * of the archer deal damage.
     */
    public enum Role {
        /**
         * Tank or control.
         */
        TANK,
        DAMAGE,
        /**
         * Support or utility.
         */
        SUPPORT
    }
}
