package io.github.asdru22.fridium.content.enchantments;

import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.stats.Stat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every enchantment in the game, and which of them cannot share an item. No item is made with one: they are applied
 * to an item during play.
 */
public final class Enchantments {
    /**
     * Raises defense by 5 per level.
     */
    public static final EnchantmentDef PROTECTION = EnchantmentDef.ofBonuses("protection", "Protection", 4,
        "+5 defense per level", level -> List.of(Bonus.flat(Stat.DEFENSE, 5 * level)));
    /**
     * Raises maximum health by 10 per level.
     */
    public static final EnchantmentDef GROWTH = EnchantmentDef.ofBonuses("growth", "Growth", 4,
        "+10 max health per level", level -> List.of(Bonus.flat(Stat.MAX_HEALTH, 10 * level)));
    /**
     * Heals its wearer a little on each hit they land.
     */
    public static final EnchantmentDef LEECH = EnchantmentDef.ofPerks("leech", "Leech", 3,
        "Heals 1 health per level on each hit landed", level -> List.of(new HealOnHit(level)));
    /**
     * Hurts back whoever hits its wearer.
     */
    public static final EnchantmentDef THORNS = EnchantmentDef.ofPerks("thorns", "Thorns", 3,
        "Deals 2 damage per level back to attackers", level -> List.of(new Thorns(2 * level)));

    private static final Map<String, EnchantmentDef> BY_ID = new LinkedHashMap<>();
    /**
     * For each enchantment, those that cannot share an item with it. Symmetric.
     */
    private static final Map<EnchantmentDef, Set<EnchantmentDef>> EXCLUDED = new HashMap<>();

    static {
        for (var def : new EnchantmentDef[]{PROTECTION, GROWTH, LEECH, THORNS}) {
            if (BY_ID.put(def.id(), def) != null) throw new IllegalStateException("Duplicate enchantment id " + def.id());
        }
        // Armour either hardens or bristles.
        exclusive(PROTECTION, THORNS);
    }

    private Enchantments() {
    }

    /**
     * Makes every two of {@code group} unable to share an item.
     */
    private static void exclusive(EnchantmentDef... group) {
        for (var a : group)
            for (var b : group)
                if (a != b) EXCLUDED.computeIfAbsent(a, k -> new HashSet<>()).add(b);
    }

    /**
     * Whether one item may hold both {@code a} and {@code b}. An enchantment is compatible with itself: applying it
     * again changes its level.
     */
    public static boolean compatible(EnchantmentDef a, EnchantmentDef b) {
        return !EXCLUDED.getOrDefault(a, Set.of()).contains(b);
    }

    /**
     * The enchantment with {@code id}, for what arrives over the network; code names them by their constants.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EnchantmentDef get(String id) {
        var def = BY_ID.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown enchantment " + id);
        return def;
    }

    public static List<EnchantmentDef> all() {
        return List.copyOf(BY_ID.values());
    }
}
