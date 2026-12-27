package io.github.asdru22.fridium.content.enchantments;

import io.github.asdru22.fridium.combat.perks.Ambush;
import io.github.asdru22.fridium.combat.perks.Finisher;
import io.github.asdru22.fridium.combat.perks.Getaway;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.LastStand;
import io.github.asdru22.fridium.combat.perks.ManaOnKill;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.stats.Stat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Every enchantment in the game, and which of them cannot share an item. No item is made with one: they are bought
 * for an item during play. Every kind of item must have at least three it can hold together, so that it always has
 * three to offer while it holds none ({@link io.github.asdru22.fridium.items.OfferRoll}).
 */
public final class Enchantments {
    /**
     * Declared before the constants: each registers itself here as {@link EnchantmentDef#ofBonuses} or
     * {@link EnchantmentDef#ofPerks} builds it.
     */
    static final Registry<String, EnchantmentDef> REGISTRY = new Registry<>("enchantment", EnchantmentDef::id);

    private static final Set<ItemType> WEAPONS = wornIn(EquipSlot.WEAPON);
    private static final Set<ItemType> ARMOR = wornIn(EquipSlot.HELMET, EquipSlot.CHESTPLATE, EquipSlot.BOOTS);

    /**
     * Raises defense by 5 per level.
     */
    public static final EnchantmentDef PROTECTION = EnchantmentDef.ofBonuses("protection", 4, ARMOR, 20,
        level -> List.of(Bonus.flat(Stat.DEFENSE, 5 * level)));
    /**
     * Raises maximum health by 10 per level.
     */
    public static final EnchantmentDef GROWTH = EnchantmentDef.ofBonuses("growth", 4,
        wornIn(EquipSlot.HELMET, EquipSlot.CHESTPLATE, EquipSlot.BOOTS, EquipSlot.ARTEFACT_1), 20,
        level -> List.of(Bonus.flat(Stat.MAX_HEALTH, 10 * level)));
    /**
     * Heals its wearer a little on each hit they land.
     */
    public static final EnchantmentDef LEECH = EnchantmentDef.ofPerks("leech", 3, WEAPONS, 30,
        level -> List.of(new HealOnHit(level)));
    /**
     * Hurts back whoever hits its wearer.
     */
    public static final EnchantmentDef THORNS = EnchantmentDef.ofPerks("thorns", 3, ARMOR, 18,
        level -> List.of(new Thorns(2 * level)));
    /**
     * Hits a foe still at full health 30% harder per level: rewards opening on a fresh one.
     */
    public static final EnchantmentDef AMBUSH = EnchantmentDef.ofPerks("ambush", 4, WEAPONS, 15,
        level -> List.of(new Ambush(30 * level)));
    /**
     * Hits a badly hurt foe 15% harder per level: rewards finishing one off before turning to the next.
     */
    public static final EnchantmentDef FINISHER = EnchantmentDef.ofPerks("finisher", 4, WEAPONS, 25,
        level -> List.of(new Finisher(15 * level)));
    /**
     * Gives back 4 mana per level on each kill, for more abilities in a fight with many weak foes.
     */
    public static final EnchantmentDef SIPHON = EnchantmentDef.ofPerks("siphon", 3,
        wornIn(EquipSlot.WEAPON, EquipSlot.HELMET, EquipSlot.ARTEFACT_1), 20,
        level -> List.of(new ManaOnKill(4 * level)));
    /**
     * Keeps its wearer alive through a killing hit once every 3 minutes, one less per level, with a short shield to get
     * away behind.
     */
    public static final EnchantmentDef LAST_STAND = EnchantmentDef.ofPerks("last_stand", 3,
        wornIn(EquipSlot.CHESTPLATE), 30, level -> List.of(new LastStand(240 - 60 * level, 10 * level)));
    /**
     * Walks 15% faster per level for a moment after being hurt, to step out of what comes next.
     */
    public static final EnchantmentDef GETAWAY = EnchantmentDef.ofPerks("getaway", 3,
        wornIn(EquipSlot.BOOTS, EquipSlot.ARTEFACT_1), 18, level -> List.of(new Getaway(level)));

    /**
     * For each enchantment, those that cannot share an item with it. Symmetric.
     */
    private static final Map<EnchantmentDef, Set<EnchantmentDef>> EXCLUDED = new HashMap<>();

    static {
        // Armour either hardens or bristles.
        exclusive(PROTECTION, THORNS);
    }

    private Enchantments() {
    }

    /**
     * Every kind of item worn in one of {@code slots}, so a new kind of weapon can hold what weapons do.
     */
    private static Set<ItemType> wornIn(EquipSlot... slots) {
        return Stream.of(ItemType.values()).filter(type -> Stream.of(slots).anyMatch(type::fits))
            .collect(Collectors.toUnmodifiableSet());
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
        return REGISTRY.get(id);
    }

    public static List<EnchantmentDef> all() {
        return REGISTRY.all();
    }
}
