package io.github.asdru22.fridium.content;

import java.util.ArrayList;
import java.util.List;

/**
 * What a skill, item, enchantment or set says it does: the bundle text under each of {@code keys}, in order and joined
 * by spaces, with {@code args} filling their placeholders. Held by the def it describes, so it can name the def's own
 * numbers and they cannot drift from what the def does. {@link io.github.asdru22.fridium.ui.Descriptions} turns it into
 * text.
 *
 * @param keys bundle keys, at least one
 * @param args the numbers every key's text may name
 */
public record Description(List<String> keys, DescriptionArgs args) {
    public Description {
        if (keys.isEmpty()) throw new IllegalArgumentException("a description needs text");
        keys = List.copyOf(keys);
    }

    /**
     * The text under {@code key}, naming {@code args}.
     */
    public static Description of(String key, DescriptionArgs args) {
        return new Description(List.of(key), args);
    }

    /**
     * The bundle key of the description of the {@code kind} named {@code id}, as {@code skill.dash.description}.
     */
    public static String key(String kind, String id) {
        return kind + "." + id + ".description";
    }

    /**
     * This description, then the text under {@code key}, which may name {@code more} as well.
     */
    public Description then(String key, DescriptionArgs more) {
        var all = new ArrayList<>(keys);
        all.add(key);
        return new Description(all, args.and(more));
    }
}
