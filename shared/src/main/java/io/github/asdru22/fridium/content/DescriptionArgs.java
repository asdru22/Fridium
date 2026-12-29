package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The numbers a {@link Description} names, worked out from the stats of the hero reading it, so the text says what
 * that hero would really deal, heal or get. Each key is a placeholder of the description's bundle text, such as
 * {@code damage} for {@code {damage}}; values are plain numbers, printed by {@link io.github.asdru22.fridium.ui.Descriptions}
 * (content is shared with the server and formats nothing). Things whose numbers a description names extend it:
 * abilities, artefact actions, totem actions, perks; each returns its own numbers, and none is asked what kind it is.
 */
@FunctionalInterface
public interface DescriptionArgs {
    /**
     * No numbers: the description is plain text.
     */
    DescriptionArgs NONE = stats -> Map.of();

    Map<String, Double> args(StatsComponent stats);

    /**
     * These numbers and {@code more}'s; on a shared key, {@code more} wins.
     */
    default DescriptionArgs and(DescriptionArgs more) {
        return stats -> {
            var all = new HashMap<>(args(stats));
            all.putAll(more.args(stats));
            return all;
        };
    }

    /**
     * One number that does not depend on the hero.
     */
    static DescriptionArgs of(String key, double value) {
        return stats -> Map.of(key, value);
    }

    /**
     * One number per stat that {@code node} changes, keyed by the stat's name in lower case ({@code max_health}), as
     * its modifiers are written: a percent as the percent ({@code 25} for +25%), and so a chance
     * ({@link io.github.asdru22.fridium.stats.Stat#chance}; {@code 4} for +0.04). Several modifiers of one stat add up.
     * Fixed: read once, now.
     */
    static DescriptionArgs of(StatNode node) {
        var args = new HashMap<String, Double>();
        for (var m : node.modifiers()) {
            boolean share = m.stat().chance() && m.type() == StatNode.Type.FLAT;
            double value = m.type().given(m.value()) * (share ? 100 : 1);
            args.merge(m.stat().name().toLowerCase(Locale.ROOT), value, Double::sum);
        }
        var fixed = Map.copyOf(args);
        return stats -> fixed;
    }

    /**
     * The numbers of every one of {@code parts}, later ones winning on a shared key.
     */
    static DescriptionArgs all(List<? extends DescriptionArgs> parts) {
        DescriptionArgs all = NONE;
        for (var part : parts) all = all.and(part);
        return all;
    }
}
