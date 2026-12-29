package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;
import io.github.asdru22.fridium.ui.Descriptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleFunction;

/**
 * Client side: the lines of an item's tooltip, top to bottom: its name (bigger), its type, one line per stat modifier, one
 * per enchantment (such as "Protection II"), and its armor set with how many of its pieces are worn.
 * The detailed tooltip (Ctrl held) puts the item's level in the type's line ("Level 24 Bow") and adds what an artefact, or any other item that says so, does, what each enchantment does, what the set gives (grayed out until all its pieces
 * are worn), the set's pieces, those worn brighter, the item's lore in gray italics, then what it sells for, and last a
 * warning when the player's hero cannot equip it.
 * {@link io.github.asdru22.fridium.systems.render.hud.window.InventoryTab} draws them. An empty line comes before the
 * stats, the enchantments, the set and the lore, each only when the item has some, and before those last lines.
 */
public final class ItemTooltip {
    /**
     * Leading spaces of a line that belongs to the one above it.
     */
    private static final String INDENT = "  ";
    /**
     * How many times bigger than other lines the item's name is drawn.
     */
    private static final float NAME_SCALE = 1.2f;

    private ItemTooltip() {
    }

    /**
     * Such as "Sells for 15 coins".
     */
    static String sellText(ItemDef itemDef) {
        return itemDef.value() == 1 ? Text.get(Txt.TOOLTIP_SELLS_ONE, itemDef.value())
            : Text.get(Txt.TOOLTIP_SELLS, itemDef.value());
    }

    /**
     * The tooltip of {@code item}, as seen by the owner of {@code inventory}: its hero decides whether the item can be
     * used, its worn items how much of a set is on, its {@code stats} the numbers descriptions name ({@link Descriptions}).
     * Every number is as it applies at the item's level.
     */
    public static List<Line> of(ItemInstance item, InventoryComponent inventory, StatsComponent stats,
                                boolean detailed) {
        var itemDef = item.def();
        var hero = inventory.hero();
        var lines = new ArrayList<Line>();
        var type = itemDef.type();
        lines.add(new Line(Text.item(itemDef), RarityLooks.color(itemDef.rarity()), NAME_SCALE));
        var typeName = Text.itemType(type);
        lines.add(new Line(detailed ? Text.get(Txt.TOOLTIP_LEVEL, item.level(), typeName) : typeName, Palette.LOCKED));
        if (detailed && itemDef.described()) lines.add(new Line(Descriptions.of(item.description(), stats), Palette.DETAIL));
        var modifiers = new ArrayList<Line>();
        for (var m : item.stats().modifiers()) modifiers.add(new Line(describe(m, itemDef.combo()), Palette.READY));
        addSection(lines, modifiers);
        var enchants = new ArrayList<Line>();
        for (var e : item.enchants()) {
            enchants.add(new Line(name(e), Palette.ENCHANT));
            if (detailed) enchants.add(new Line(INDENT + Descriptions.of(e.def().description(e.level(), item.level()), stats),
                Palette.DETAIL));
        }
        addSection(lines, enchants);
        var set = new ArrayList<Line>();
        if (itemDef.set() != null) addSet(set, item, inventory, stats, detailed);
        addSection(lines, set);
        if (!detailed) return lines;
        if (itemDef.lore())
            addSection(lines, Text.itemLore(itemDef).lines().map(l -> new Line(l, Palette.LORE, 1, true)).toList());
        var footer = new ArrayList<Line>();
        footer.add(new Line(sellText(itemDef), Palette.GOLD));
        if (!Heroes.of(hero).canUse(type)) footer.add(new Line(Text.get(Txt.TOOLTIP_CANNOT_USE, Text.hero(hero)), Palette.DENIED));
        addSection(lines, footer);
        return lines;
    }

    /**
     * Appends {@code section} after an empty line, so stats, enchantments and set read apart; an empty section adds
     * nothing, not even the empty line.
     */
    private static void addSection(List<Line> lines, List<Line> section) {
        if (section.isEmpty()) return;
        lines.add(Line.BLANK);
        lines.addAll(section);
    }

    /**
     * The name of the set {@code item} is of with its pieces worn, such as "Ironclad set (2/3)"; detailed, what it gives and
     * each of its pieces.
     */
    private static void addSet(List<Line> lines, ItemInstance item, InventoryComponent inventory, StatsComponent stats,
                               boolean detailed) {
        var set = item.def().set();
        var pieces = Items.all().stream().filter(i -> i.set() == set).toList();
        int worn = (int) pieces.stream().filter(p -> worn(p, inventory)).count();
        boolean active = worn >= ArmorSetDef.PIECES;
        lines.add(new Line(Text.get(Txt.TOOLTIP_SET, Text.set(set), worn, ArmorSetDef.PIECES),
            active ? Palette.GOLD : Palette.LOCKED));
        if (!detailed) return;
        lines.add(new Line(INDENT + Descriptions.of(set.description(setLevel(item, inventory)), stats), active ? Palette.READY : Palette.LOCKED));
        for (var piece : pieces)
            lines.add(new Line(INDENT + Text.item(piece), worn(piece, inventory) ? Palette.DETAIL : Palette.LOCKED));
    }

    /**
     * The level the set of {@code item} has with it worn: the lowest of its own and of the other pieces worn.
     */
    private static int setLevel(ItemInstance item, InventoryComponent inventory) {
        return Arrays.stream(EquipSlot.values()).filter(slot -> !item.def().type().fits(slot))
            .flatMap(slot -> inventory.equipped(slot).stream()).filter(other -> other.def().set() == item.def().set())
            .mapToInt(ItemInstance::level).reduce(item.level(), Math::min);
    }

    /**
     * Whether {@code piece} is equipped in its slot.
     */
    private static boolean worn(ItemDef piece, InventoryComponent inventory) {
        return inventory.equipped(piece.type().slot()).filter(item -> item.def() == piece).isPresent();
    }

    /**
     * Such as "Protection II".
     */
    public static String name(Enchant enchant) {
        return Text.enchantment(enchant.def()) + " " + roman(enchant.level());
    }

    /**
     * {@code level} in roman numerals, such as {@code IV}; levels stay small.
     */
    static String roman(int level) {
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] numerals = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        var s = new StringBuilder();
        for (int i = 0; i < values.length; i++)
            for (; level >= values[i]; level -= values[i]) s.append(numerals[i]);
        return s.toString();
    }

    /**
     * Such as {@code +7 RANGE}, {@code +40% DAMAGE} or {@code *1.5 DAMAGE}: flat values signed, percents signed and
     * times 100 (the modifier holds a fraction), multipliers after a {@code *}.
     */
    public static String describe(StatNode.Modifier m) {
        return AMOUNTS.get(m.type()).apply(m.value()) + " " + Text.stat(m.stat());
    }

    /**
     * Like {@link #describe(StatNode.Modifier)}, but a weapon's flat damage is shown per strike of its {@code combo}
     * (null for anything but a melee weapon): {@code +11x2 Damage} when every strike deals the same, else from the
     * weakest strike to the strongest, {@code +5.5 to +11 Damage}. Percents and multipliers apply to each strike alike,
     * so they read as usual.
     */
    public static String describe(StatNode.Modifier m, Combo combo) {
        if (combo == null || combo.strikes() < 2 || m.stat() != Stat.DAMAGE || m.type() != StatNode.Type.FLAT)
            return describe(m);
        var stat = Text.stat(m.stat());
        double min = Collections.min(combo.percents()) / 100, max = Collections.max(combo.percents()) / 100;
        if (min == max) return Text.get(Txt.TOOLTIP_STRIKES_ALIKE, signed(m.value() * min), combo.strikes(), stat);
        return Text.get(Txt.TOOLTIP_STRIKES_RANGE, signed(m.value() * min), signed(m.value() * max), stat);
    }

    /**
     * How each modifier kind writes its amount. One entry per {@link StatNode.Type}: a missing one fails when the class
     * loads, not when an item first shows.
     */
    private static final Map<StatNode.Type, DoubleFunction<String>> AMOUNTS = amounts();

    private static Map<StatNode.Type, DoubleFunction<String>> amounts() {
        var m = new EnumMap<StatNode.Type, DoubleFunction<String>>(StatNode.Type.class);
        m.put(StatNode.Type.FLAT, ItemTooltip::signed);
        m.put(StatNode.Type.PERCENT, v -> signed(v * 100) + "%");
        m.put(StatNode.Type.MULTIPLIER, v -> "*" + number(v));
        for (var t : StatNode.Type.values())
            if (!m.containsKey(t)) throw new IllegalStateException("no tooltip amount for " + t);
        return m;
    }

    private static String signed(double v) {
        return (v < 0 ? "-" : "+") + number(Math.abs(v));
    }

    /**
     * At most two decimals, without trailing zeros: {@code 40}, {@code 1.5}, {@code 0.25}. Rounding first keeps a
     * fraction times 100, such as {@code 0.4 * 100}, from showing as {@code 40.0}.
     */
    public static String number(double v) {
        var s = String.format(Locale.ROOT, "%.2f", v);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    /**
     * One line of text, {@code scale} times the font's size (the item's name is drawn bigger), slanted if {@code italic}.
     */
    public record Line(String text, Color color, float scale, boolean italic) {
        /**
         * An empty line between sections.
         */
        static final Line BLANK = new Line("", Palette.LOCKED);

        public Line(String text, Color color) {
            this(text, color, 1);
        }

        public Line(String text, Color color, float scale) {
            this(text, color, scale, false);
        }
    }
}
