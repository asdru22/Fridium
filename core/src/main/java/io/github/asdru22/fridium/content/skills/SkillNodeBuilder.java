package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.function.Function;

/**
 * Builds a {@link SkillNode} of a tree with archetypes: one with a cell of its own, whose cost and gate come from its
 * {@link SkillKind}. Start with {@link SkillNode#builder}.
 */
public final class SkillNodeBuilder {
    private final String id;
    private final SkillKind kind;
    private Archetype archetype;
    private SkillNode.Spot spot;
    private Need requires = Need.none();
    private SkillNode touches;
    private String combo;
    private Ability ability;
    private Function<Source, StatNode> effect = s -> StatNode.empty();

    SkillNodeBuilder(String id, SkillKind kind) {
        this.id = id;
        this.kind = kind;
    }

    /**
     * The archetype whose region it is in; without this it is on the spine.
     */
    public SkillNodeBuilder in(Archetype archetype) {
        this.archetype = archetype;
        return this;
    }

    /**
     * Its cell in the drawn tree, counted from the left and from the top. Required.
     */
    public SkillNodeBuilder at(int col, int row) {
        this.spot = new SkillNode.Spot(col, row);
        return this;
    }

    /**
     * The skills it hangs below, all needed and each joined to it by a line.
     */
    public SkillNodeBuilder below(SkillNode... parents) {
        this.requires = Need.all(parents);
        return this;
    }

    /**
     * The ability it improves: needed like a parent, but no line is drawn to it.
     *
     * @throws IllegalArgumentException for a skill that is not an {@link SkillKind#ABILITY}
     */
    public SkillNodeBuilder touches(SkillNode ability) {
        if (ability.kind() != SkillKind.ABILITY)
            throw new IllegalArgumentException(id + " touches " + ability.id() + ", which is not an ability");
        this.touches = ability;
        return this;
    }

    /**
     * The stat modifiers it adds, named by its description as {@link SkillNode#of} does.
     */
    public SkillNodeBuilder stats(Function<Source, StatNode> effect) {
        this.effect = effect;
        return this;
    }

    /**
     * For an {@link SkillKind#ABILITY}: lets the hero cast {@code ability} with {@code combo}.
     */
    public SkillNodeBuilder casts(String combo, Ability ability) {
        this.combo = combo;
        this.ability = ability;
        return this;
    }

    /**
     * For a {@link SkillKind#CHANGE}: {@link #touches} the skill {@code from} and casts {@code into} with its combo,
     * instead of its ability.
     */
    public SkillNodeBuilder changes(SkillNode from, Ability into) {
        return touches(from).casts(from.combo(), into);
    }

    /**
     * @throws IllegalArgumentException for parts that are missing or do not suit its kind
     */
    public SkillNode build() {
        if (spot == null) throw new IllegalArgumentException(id + " has no cell");
        if (kind.binds() != (ability != null))
            throw new IllegalArgumentException(id + (ability == null ? " binds no ability" : " may not bind an ability"));
        if (kind.change() && touches == null) throw new IllegalArgumentException(id + " changes no ability");
        if (kind.gate() > 0 && archetype == null)
            throw new IllegalArgumentException(id + " has a gate but no archetype to count");
        if (ability == null)
            return new SkillNode(id, SkillNode.describe(id, effect), kind, archetype, spot, null, touches, requires,
                kind.cost(), effect, a -> {
            });
        // Captured here, so changing the builder afterwards does not change the node.
        var clicks = combo;
        var cast = ability;
        return new SkillNode(id, SkillNode.describe(id, cast), kind, archetype, spot, clicks, touches, requires,
            kind.cost(), effect, a -> a.bind(clicks, cast));
    }
}
