package io.github.asdru22.fridium.content.skills;

/**
 * What a {@link SkillNode} is to its tree, and what follows from that for a node made with {@link SkillNodeBuilder}:
 * its cost and its gate. {@code docs/skill-tree-design.md} tells the kinds apart.
 */
public enum SkillKind {
    /**
     * One of the abilities, cast with its own combo.
     */
    ABILITY(1, 0),
    /**
     * A small bonus to stats.
     */
    STAT(1, 0),
    /**
     * Improves an ability in a way that suits every version of it.
     */
    UPGRADE(2, 0),
    /**
     * Makes an ability stronger; each version of it reads that its own way.
     */
    POWER(2, 0),
    /**
     * Gives an ability a different job. Two changes of one ability are {@link SkillTree#rivals rivals}.
     */
    CHANGE(3, 0),
    /**
     * Improves one version of an ability only.
     */
    VERSION(2, 0),
    /**
     * The big upgrade halfway down an archetype.
     */
    MILESTONE(4, 4),
    /**
     * The last and biggest upgrade of an archetype.
     */
    FINAL_FORM(5, 7);

    private final int cost;
    private final int gate;

    SkillKind(int cost, int gate) {
        this.cost = cost;
        this.gate = gate;
    }

    /**
     * Skill points it costs.
     */
    public int cost() {
        return cost;
    }

    /**
     * How many other skills of its archetype must be unlocked first; 0 for no gate.
     */
    public int gate() {
        return gate;
    }

    /**
     * Whether it replaces what an ability already unlocked does.
     */
    public boolean change() {
        return this == CHANGE;
    }

    /**
     * Whether it binds an ability to a combo.
     */
    public boolean binds() {
        return this == ABILITY || this == CHANGE;
    }
}
