package io.github.asdru22.fridium.ui;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Client side: turns a {@link Description} into the text a player reads, its placeholders ({@code {damage}}) filled
 * with its numbers for {@code stats}, each printed by {@link Numbers#compact}. The only place a description is put
 * together, so every one reads the same way.
 */
public final class Descriptions {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z_]+)}");

    private Descriptions() {
    }

    /**
     * {@code description} as read by a hero with {@code stats}.
     *
     * @throws IllegalArgumentException when its text names a number it does not give
     */
    public static String of(Description description, StatsComponent stats) {
        var args = description.args().args(stats);
        return description.keys().stream().map(key -> fill(key, Text.template(key), args))
            .collect(Collectors.joining(" "));
    }

    /**
     * {@code template} with each placeholder replaced by its number in {@code args}.
     *
     * @param key names the text in the error when a number is missing
     * @throws IllegalArgumentException when {@code template} names a number {@code args} lacks
     */
    static String fill(String key, String template, Map<String, Double> args) {
        return PLACEHOLDER.matcher(template)
            .replaceAll(match -> Matcher.quoteReplacement(number(key, match.group(1), args)));
    }

    /**
     * {@code before} as {@link #of} words it, each number that is another one in {@code after}, the same description of
     * something stronger, followed by what it becomes, as in "Heals 20 > 25 health".
     *
     * @throws IllegalArgumentException when its text names a number either does not give
     */
    public static String change(Description before, Description after, StatsComponent stats) {
        Map<String, Double> from = before.args().args(stats), to = after.args().args(stats);
        return before.keys().stream().map(key -> PLACEHOLDER.matcher(Text.template(key)).replaceAll(match -> {
            String was = number(key, match.group(1), from), is = number(key, match.group(1), to);
            return Matcher.quoteReplacement(was.equals(is) ? was : Text.get(Txt.RAISE_CHANGE, was, is));
        })).collect(Collectors.joining(" "));
    }

    private static String number(String key, String name, Map<String, Double> args) {
        var value = args.get(name);
        if (value == null) throw new IllegalArgumentException(key + ": no number for {" + name + "}");
        return Numbers.compact(value);
    }
}
