package io.github.asdru22.fridium.content.enchantments;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every enchantment in the game. No item is made with one: they are applied to an item during play.
 */
public final class Enchantments {
    /**
     * Raises defense.
     */
    public static final EnchantmentDef PROTECTION = new EnchantmentDef("protection", "Protection", 4);
    /**
     * Raises maximum health.
     */
    public static final EnchantmentDef GROWTH = new EnchantmentDef("growth", "Growth", 4);
    /**
     * Heals its wearer a little on each hit they land.
     */
    public static final EnchantmentDef LEECH = new EnchantmentDef("leech", "Leech", 3);

    private static final Map<String, EnchantmentDef> BY_ID = new LinkedHashMap<>();

    static {
        for (var def : new EnchantmentDef[]{PROTECTION, GROWTH, LEECH}) {
            if (BY_ID.put(def.id(), def) != null) throw new IllegalStateException("Duplicate enchantment id " + def.id());
        }
    }

    private Enchantments() {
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
