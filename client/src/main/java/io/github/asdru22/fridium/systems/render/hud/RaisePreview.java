package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.Descriptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Client side: what raising an item to another level changes, a line for each number it has that grows, as it is and as
 * it will be: its stats, what it does and its enchantments. Worded as in its {@link ItemTooltip}. What stays the same is
 * left out. A weapon also says that more than itself grows with it ({@link io.github.asdru22.fridium.stats.Strength}).
 */
public final class RaisePreview {
    private RaisePreview() {
    }

    /**
     * What {@code item} gains at level {@code to}, for a hero with {@code stats}; empty if no number of it grows.
     */
    public static List<ItemTooltip.Line> of(ItemInstance item, int to, StatsComponent stats) {
        var raised = item.raised(to);
        var lines = new ArrayList<ItemTooltip.Line>();
        var def = item.def();
        var before = item.stats().modifiers();
        var after = raised.stats().modifiers();
        var told = new HashSet<String>();
        for (int i = 0; i < before.size(); i++) {
            String was = ItemTooltip.describe(before.get(i), def.combo()), is = ItemTooltip.describe(after.get(i), def.combo());
            if (was.equals(is)) continue;
            told.add(before.get(i).stat().name().toLowerCase(Locale.ROOT));
            lines.add(new ItemTooltip.Line(Text.get(Txt.RAISE_CHANGE, was, is), Palette.READY));
        }
        if (def.described()) {
            // A stat the lines above tell of is no reason to repeat a whole text that names it too.
            var grows = grown(item.description().args().args(stats), raised.description().args().args(stats));
            if (!told.containsAll(grows))
                change(item.description(), raised.description(), stats)
                    .ifPresent(text -> lines.add(new ItemTooltip.Line(text, Palette.DETAIL)));
        }
        if (def.type().fits(EquipSlot.WEAPON))
            lines.add(new ItemTooltip.Line(Text.get(Txt.RAISE_WEAPON), Palette.DETAIL));
        for (var enchant : item.enchants())
            change(enchant.def().description(enchant.level(), item.level()), enchant.def().description(enchant.level(), to),
                stats).ifPresent(text -> lines.add(new ItemTooltip.Line(ItemTooltip.name(enchant) + ": " + text,
                Palette.ENCHANT)));
        return lines;
    }

    /**
     * {@link Descriptions#change}, or empty if no number the text names changes.
     */
    private static Optional<String> change(Description before, Description after, StatsComponent stats) {
        return Optional.of(Descriptions.change(before, after, stats))
            .filter(text -> !text.equals(Descriptions.of(before, stats)));
    }

    /**
     * The names of the numbers of {@code after} that are others in {@code before}.
     */
    private static Set<String> grown(Map<String, Double> before, Map<String, Double> after) {
        var grown = new HashMap<>(after);
        grown.entrySet().removeAll(before.entrySet());
        return grown.keySet();
    }
}
