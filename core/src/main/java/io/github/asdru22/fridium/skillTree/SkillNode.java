package io.github.asdru22.fridium.skillTree;

import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One skill of a {@link SkillTree}: it costs {@code cost} points, needs every skill in {@code requires} unlocked
 * first, and when unlocked adds the stat modifiers of {@code effect} and runs {@code grant} on the hero's abilities.
 */
public record SkillNode(String id, Set<String> requires, int cost, Function<Source, StatNode> effect,
                        Consumer<AbilitiesComponent> grant) {

    /**
     * A skill that only changes stats.
     */
    public static SkillNode of(String id, int cost, Function<Source, StatNode> effect, String... requires) {
        return new SkillNode(id, Set.of(requires), cost, effect, a -> {
        });
    }

    /**
     * A skill that lets the hero cast {@code ability} with {@code combo}, such as {@code "RRR"}.
     */
    public static SkillNode ability(String id, int cost, String combo, Ability ability, String... requires) {
        return new SkillNode(id, Set.of(requires), cost, s -> StatNode.empty(), a -> a.bind(combo, ability));
    }

    /**
     * Fresh node per hero; the skill id is the source so respec can remove it.
     */
    public StatNode build() {
        return effect.apply(new Source.Skill(id));
    }
}
