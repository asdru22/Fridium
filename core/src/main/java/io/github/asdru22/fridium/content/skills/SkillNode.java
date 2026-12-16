package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * One skill of a {@link SkillTree}: it costs {@code cost} points, needs what {@code requires} names unlocked first
 * (skills already built, so a skill that does not exist cannot be named), and when unlocked adds the stat modifiers of
 * {@code effect} and runs {@code grant} on the hero's abilities. Its children are not stored: {@link SkillTree#children}
 * derives them from {@code requires}.
 * {@code name} and {@code description} are what the skill tree screen shows.
 */
public record SkillNode(String id, String name, String description, String combo, Need requires, int cost,
                        Function<Source, StatNode> effect, Consumer<AbilitiesComponent> grant) {

    /**
     * A skill that only changes stats, needing all of {@code requires}.
     */
    public static SkillNode of(String id, String name, String description, int cost,
                               Function<Source, StatNode> effect, SkillNode... requires) {
        return of(id, name, description, cost, effect, Need.all(requires));
    }

    /**
     * A skill that only changes stats.
     */
    public static SkillNode of(String id, String name, String description, int cost,
                               Function<Source, StatNode> effect, Need requires) {
        return new SkillNode(id, name, description, null, requires, cost, effect, a -> {
        });
    }

    /**
     * A skill that lets the hero cast {@code ability} with {@code combo}, such as {@code "RRR"}. It takes the ability's
     * name, and the description gets its mana cost and cooldown, so they cannot drift from the ability. Needs all of
     * {@code requires}.
     */
    public static SkillNode ability(String id, String description, int cost, String combo, Ability ability,
                                    SkillNode... requires) {
        return ability(id, description, cost, combo, ability, Need.all(requires));
    }

    /**
     * {@link #ability(String, String, int, String, Ability, SkillNode...)} with any {@link Need}.
     */
    public static SkillNode ability(String id, String description, int cost, String combo, Ability ability,
                                    Need requires) {
        var text = description + " Costs " + Math.round(ability.manaCost()) + " mana.";
        if (ability.cooldown() > 0) text += " Recharges in " + Math.round(ability.cooldown()) + "s.";
        return new SkillNode(id, ability.name(), text, combo, requires, cost,
            s -> StatNode.empty(), a -> a.bind(combo, ability));
    }

    /**
     * The clicks to cast the ability, as in "(R-L-L)"; null for a skill that is not an ability.
     */
    public String clicks() {
        if (combo == null) return null;
        return combo.chars().mapToObj(c -> String.valueOf((char) c)).collect(Collectors.joining("-"));
    }

    /**
     * Fresh node per hero; the skill id is the source so respec can remove it.
     */
    public StatNode build() {
        return effect.apply(new Source.Skill(id));
    }
}
