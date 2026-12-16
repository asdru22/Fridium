package io.github.asdru22.fridium.ui;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.Description;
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
        return PLACEHOLDER.matcher(template).replaceAll(match -> {
            var value = args.get(match.group(1));
            if (value == null) throw new IllegalArgumentException(key + ": no number for {" + match.group(1) + "}");
            return Matcher.quoteReplacement(Numbers.compact(value));
        });
    }
}
