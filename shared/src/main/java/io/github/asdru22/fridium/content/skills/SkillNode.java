package io.github.asdru22.fridium.content.skills;

import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;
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
 * Its name and {@code description} are what the skill tree screen shows: the bundle's {@code skill.<id>.name} and
 * {@code skill.<id>.description}.
 * <p>
 * A node of a tree with archetypes is made with {@link #builder}; the other factories make nodes with no archetype or
 * cell, which {@link SkillTree#layout} places by depth.
 *
 * @param kind      what it is to its tree
 * @param archetype the region it is in; null on the spine, and in a tree without archetypes
 * @param spot      its cell in the drawn tree; null for a tree placed by depth
 * @param combo     the clicks that cast the ability it binds; null if it binds none
 * @param touches   the ability skill it improves or changes, needed as well as {@code requires} but with no line drawn
 *                  to it; null for none
 * @param requires  the skills it hangs below; every one is a line in the drawn tree
 * @param perks     what the hero does about its hits from then on, whatever it wears
 */
public record SkillNode(String id, Description description, SkillKind kind, Archetype archetype, Spot spot,
                        String combo, SkillNode touches, Need requires, int cost,
                        Function<Source, StatNode> effect, Consumer<AbilitiesComponent> grant, List<Perk> perks) {
    /**
     * The cell a designer chose for a node, counted from the left and from the top.
     */
    public record Spot(int col, int row) {
        public Spot {
            if (col < 0 || row < 0) throw new IllegalArgumentException("No cell " + col + "," + row);
        }
    }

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
     * A node of a tree with archetypes, with a cell of its own.
     */
    public static SkillNodeBuilder builder(String id, SkillKind kind) {
        return new SkillNodeBuilder(id, kind);
    }

    /**
     * A skill that only changes stats, needing all of {@code requires}.
     */
    public static SkillNode of(String id, int cost, Function<Source, StatNode> effect, SkillNode... requires) {
        return of(id, cost, effect, Need.all(requires));
    }

    /**
     * A skill that only changes stats. Its description names each stat it changes by the stat's name in lower case,
     * as {@code {max_mana}} ({@link DescriptionArgs#of(StatNode)}), so the text follows the numbers.
     */
    public static SkillNode of(String id, int cost, Function<Source, StatNode> effect, Need requires) {
        return new SkillNode(id, describe(id, effect), SkillKind.STAT, null, null, null, null, requires, cost, effect, a -> {
        }, List.of());
    }

    /**
     * A skill that lets the hero cast {@code ability} with {@code combo}, such as {@code "RRR"}. Its description
     * names the ability's numbers ({@link Ability#args}), then its mana cost and cooldown, all for the hero reading it,
     * so they cannot drift from the ability. Needs all of {@code requires}.
     */
    public static SkillNode ability(String id, int cost, String combo, Ability ability, SkillNode... requires) {
        return ability(id, cost, combo, ability, Need.all(requires));
    }

    /**
     * {@link #ability(String, int, String, Ability, SkillNode...)} with any {@link Need}.
     */
    public static SkillNode ability(String id, int cost, String combo, Ability ability, Need requires) {
        return new SkillNode(id, describe(id, ability), SkillKind.ABILITY, null, null, combo, null, requires, cost,
            s -> StatNode.empty(), a -> a.bind(combo, ability), List.of());
    }

    /**
     * The description of a skill that changes stats, naming each of them.
     */
    static Description describe(String id, Function<Source, StatNode> effect) {
        return Description.of(key(id), DescriptionArgs.of(effect.apply(new Source.Skill(id))));
    }

    /**
     * The description of a skill that binds {@code ability}, followed by its mana cost and, if it has one, cooldown.
     */
    static Description describe(String id, Ability ability) {
        var description = Description.of(key(id), ability)
            .then(COST_KEY, stats -> Map.of("mana", ability.manaCost(stats)));
        if (ability.cooldown() > 0)
            description = description.then(COOLDOWN_KEY,
                stats -> Map.of("cooldown", (double) Combat.cooldown(stats, ability.cooldown())));
        return description;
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
