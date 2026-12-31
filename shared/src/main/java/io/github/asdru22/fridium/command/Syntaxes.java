package io.github.asdru22.fridium.command;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Every command, shared by the client, which suggests words as they are typed, and the server, which reads the line and
 * runs it. A new command is a constant here, listed in {@link #ALL}, and what it does in {@code server/Commands}.
 * Lines have no leading slash, or one that is ignored.
 */
public final class Syntaxes {
    /**
     * The most coins or XP a command names, far enough under the largest int that playing on never overflows it.
     */
    public static final int MOST = 1_000_000_000;

    public static final Param<Summonable> WHO = new Param.Choice<>("mob|npc", Summonable::all, Summonable::id);
    public static final Param<ItemDef> ITEM = new Param.Choice<>("item", Items::all, ItemDef::id);
    public static final Param<EffectDef> EFFECT = new Param.Choice<>("effect", Effects::all, EffectDef::id);
    public static final Param<Change> CHANGE =
        new Param.Choice<>("add|set|remove", () -> List.of(Change.values()), change -> change.word);
    public static final Param<Integer> COUNT = new Param.Whole("count", 1, 20);
    /**
     * Up to well past any depth a party gets to; higher ones only make numbers nobody can read.
     */
    public static final Param<Integer> ITEM_LEVEL = new Param.Whole("level", 1, 100);
    public static final Param<Integer> AMOUNT = new Param.Whole("amount", 0, MOST);
    public static final Param<Float> SECONDS = new Param.Decimal("seconds", 0.1f, 100_000);
    /**
     * How many times as strong as defined the effect is.
     */
    public static final Param<Float> AMPLIFIER = new Param.Decimal("amplifier", 0.1f, 100);
    public static final Param<Stat> STAT = new Param.Choice<>("stat", () -> List.of(Stat.values()), Stat::id);
    public static final Param<StatChange> STAT_CHANGE =
        new Param.Choice<>("add|set|reset", () -> List.of(StatChange.values()), change -> change.word);
    /**
     * Left out for a {@link StatChange} that takes none. Below 0 to take from a stat, or for one that may be negative.
     */
    public static final Param<Float> STAT_AMOUNT =
        new Param.Decimal("amount", -HeroBaseStats.MOST, HeroBaseStats.MOST);

    public static final Syntax SUMMON = Syntax.of("summon", 1, WHO, COUNT);
    public static final Syntax GIVE = Syntax.of("give", 1, ITEM, COUNT, ITEM_LEVEL);
    public static final Syntax COIN = Syntax.of("coin", 2, CHANGE, AMOUNT);
    public static final Syntax XP = Syntax.of("xp", 2, CHANGE, AMOUNT);
    public static final Syntax SKILL_POINTS = Syntax.of("skillpoints", 2, CHANGE, AMOUNT);
    public static final Syntax HEALTH = Syntax.of("health", 2, CHANGE, AMOUNT);
    public static final Syntax HEALTH_KILL = Syntax.of("health kill", 0);
    public static final Syntax EFFECT_GIVE = Syntax.of("effect give", 1, EFFECT, SECONDS, AMPLIFIER);
    public static final Syntax EFFECT_CLEAR = Syntax.of("effect clear", 0, EFFECT);
    public static final Syntax STATS = Syntax.of("stats", 2, STAT, STAT_CHANGE, STAT_AMOUNT);

    /**
     * A line is read as the first whose path it starts with, so a longer path comes before a shorter one it begins with.
     */
    public static final List<Syntax> ALL =
        List.of(SUMMON, GIVE, COIN, XP, SKILL_POINTS, HEALTH_KILL, HEALTH, EFFECT_GIVE, EFFECT_CLEAR,
            STATS);

    private Syntaxes() {
    }

    /**
     * A command and the values given to it.
     */
    public record Parsed(Syntax syntax, Arguments args) {
    }

    /**
     * Reads {@code line}.
     *
     * @throws CommandException if it is not a whole command
     */
    public static Parsed parse(String line) throws CommandException {
        var words = words(line.strip());
        for (var syntax : ALL) if (syntax.names(words)) return new Parsed(syntax, syntax.parse(words));
        var usages = usages(words.subList(0, 1));
        if (usages.isEmpty()) throw new CommandException(Txt.COMMAND_UNKNOWN, words.getFirst());
        throw new CommandException(Txt.COMMAND_USAGE, usages);
    }

    /**
     * What the last word of {@code line}, still being typed, can become; a line ending in a space starts a new one.
     */
    public static List<String> complete(String line) {
        var words = words(line.stripLeading());
        var before = words.subList(0, words.size() - 1);
        var typed = words.getLast();
        return ALL.stream().filter(syntax -> syntax.mayFollow(before))
            .flatMap(syntax -> syntax.options(before.size()).stream())
            .filter(option -> option.startsWith(typed)).distinct().toList();
    }

    /**
     * How to write the commands {@code line} may become, empty for none or while its first word is unfinished.
     */
    public static String usage(String line) {
        var words = words(line.stripLeading());
        return usages(words.subList(0, Math.max(1, words.size() - 1)));
    }

    private static String usages(List<String> words) {
        return ALL.stream().filter(syntax -> syntax.mayFollow(words)).map(Syntax::usage)
            .collect(Collectors.joining(" | "));
    }

    /**
     * At least one word, the last empty if {@code line} ends in a space.
     */
    private static List<String> words(String line) {
        return List.of((line.startsWith("/") ? line.substring(1) : line).split("\\s+", -1));
    }
}
