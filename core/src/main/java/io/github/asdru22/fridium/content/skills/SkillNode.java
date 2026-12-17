package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * One skill of a {@link SkillTree}: it costs {@code cost} points, needs what {@code requires} names unlocked first
 * (skills already built, so a skill that does not exist cannot be named), and when unlocked adds the stat modifiers of
 * {@code effect} and runs {@code grant} on the hero's abilities. Its children are not stored: {@link SkillTree#children}
 * derives them from {@code requires}.
 * {@code name} and {@code description} are what the skill tree screen shows; the description's text is the bundle's
 * {@code skill.<id>.description}.
 */
public record SkillNode(String id, String name, Description description, String combo, Need requires, int cost,
                        Function<Source, StatNode> effect, Consumer<AbilitiesComponent> grant) {
    /**
     * Bundle text after an ability's description: its mana cost, {@code {mana}}.
     */
    static final String COST_KEY = "skill.cost";
    /**
     * Bundle text after the cost of an ability with a cooldown: {@code {cooldown}} seconds, after
     * {@link io.github.asdru22.fridium.stats.Stat#COOLDOWN_REDUCTION}.
     */
    static final String COOLDOWN_KEY = "skill.cooldown";

    /**
     * A skill that only changes stats, needing all of {@code requires}.
     */
    public static SkillNode of(String id, String name, int cost, Function<Source, StatNode> effect,
                               SkillNode... requires) {
        return of(id, name, cost, effect, Need.all(requires));
    }

    /**
     * A skill that only changes stats. Its description names each stat it changes by the stat's name in lower case,
     * as {@code {max_mana}} ({@link DescriptionArgs#of(StatNode)}), so the text follows the numbers.
     */
    public static SkillNode of(String id, String name, int cost, Function<Source, StatNode> effect, Need requires) {
        var description = Description.of(key(id), DescriptionArgs.of(effect.apply(new Source.Skill(id))));
        return new SkillNode(id, name, description, null, requires, cost, effect, a -> {
        });
    }

    /**
     * A skill that lets the hero cast {@code ability} with {@code combo}, such as {@code "RRR"}. It takes the ability's
     * name, and its description names the ability's numbers ({@link Ability#args}), then its mana cost and cooldown,
     * so they cannot drift from the ability. Needs all of {@code requires}.
     */
    public static SkillNode ability(String id, int cost, String combo, Ability ability, SkillNode... requires) {
        return ability(id, cost, combo, ability, Need.all(requires));
    }

    /**
     * {@link #ability(String, int, String, Ability, SkillNode...)} with any {@link Need}.
     */
    public static SkillNode ability(String id, int cost, String combo, Ability ability, Need requires) {
        var description = Description.of(key(id), ability)
            .then(COST_KEY, DescriptionArgs.of("mana", ability.manaCost()));
        if (ability.cooldown() > 0)
            description = description.then(COOLDOWN_KEY,
                stats -> Map.of("cooldown", (double) Combat.cooldown(stats, ability.cooldown())));
        return new SkillNode(id, ability.name(), description, combo, requires, cost,
            s -> StatNode.empty(), a -> a.bind(combo, ability));
    }

    private static String key(String id) {
        return Description.key("skill", id);
    }

    /**
     * The clicks to cast the ability, as in "(R-L-L)"; empty for a skill that is not an ability.
     */
    public Optional<String> clicks() {
        return Optional.ofNullable(combo)
            .map(c -> c.chars().mapToObj(ch -> String.valueOf((char) ch)).collect(Collectors.joining("-")));
    }

    /**
     * Fresh node per hero; the skill id is the source so respec can remove it.
     */
    public StatNode build() {
        return effect.apply(new Source.Skill(id));
    }
}
