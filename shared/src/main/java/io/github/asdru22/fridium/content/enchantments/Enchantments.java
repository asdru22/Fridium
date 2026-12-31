package io.github.asdru22.fridium.content.enchantments;

import io.github.asdru22.fridium.combat.perks.Ambush;
import io.github.asdru22.fridium.combat.perks.Backstab;
import io.github.asdru22.fridium.combat.perks.Finisher;
import io.github.asdru22.fridium.combat.perks.Getaway;
import io.github.asdru22.fridium.combat.perks.Gravity;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.LastStand;
import io.github.asdru22.fridium.combat.perks.ManaOnKill;
import io.github.asdru22.fridium.combat.perks.Overkill;
import io.github.asdru22.fridium.combat.perks.Riposte;
import io.github.asdru22.fridium.combat.perks.Skewer;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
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
 * for an item during play. Artefacts hold none. Every other kind of item must have at least three it can hold together,
 * so that it always has three to offer while it holds none ({@link io.github.asdru22.fridium.items.OfferRoll}). Pieces
 * of armor share none, so each is enchanted for something else, and each kind of weapon has one of its own.
 */
public final class Enchantments {
    /**
     * Declared before the constants: each registers itself here as the factories of
     * {@link EnchantmentDef} build it.
     */
    static final Registry<String, EnchantmentDef> REGISTRY = new Registry<>("enchantment", EnchantmentDef::id);

    private static final Set<ItemType> WEAPONS = wornIn(EquipSlot.WEAPON);
    private static final Set<ItemType> HELMETS = wornIn(EquipSlot.HELMET);
    private static final Set<ItemType> CHESTPLATES = wornIn(EquipSlot.CHESTPLATE);
    private static final Set<ItemType> BOOTS = wornIn(EquipSlot.BOOTS);

    // Every weapon.

    /**
     * Heals its wearer by 1 per level on each hit they land, more on a weapon of a higher level.
     */
    public static final EnchantmentDef LEECH = EnchantmentDef.growingOfWeapon("leech", 3, WEAPONS, 30,
        (level, item) -> new HealOnHit(level * ItemGrowth.health(item)));
    /**
     * Hits a foe still at full health 30% harder per level: rewards opening on a fresh one.
     */
    public static final EnchantmentDef AMBUSH = EnchantmentDef.ofWeapon("ambush", 4, WEAPONS, 15,
        level -> new Ambush(30 * level));
    /**
     * Hits a badly hurt foe 15% harder per level: rewards finishing one off before turning to the next.
     */
    public static final EnchantmentDef FINISHER = EnchantmentDef.ofWeapon("finisher", 4, WEAPONS, 25,
        level -> new Finisher(15 * level));

    // One kind of weapon each.

    /**
     * Hits 20% harder per level just after being hurt, once: rewards a sword for staying in the fight.
     */
    public static final EnchantmentDef RIPOSTE = EnchantmentDef.ofWeapon("riposte", 4, Set.of(ItemType.SWORD), 20,
        level -> new Riposte(20 * level));
    /**
     * Hits far foes 15% harder per level: rewards a spear for keeping its distance.
     */
    public static final EnchantmentDef SKEWER = EnchantmentDef.ofWeapon("skewer", 4, Set.of(ItemType.SPEAR), 20,
        level -> new Skewer(15 * level));
    /**
     * Hits from behind 20% harder per level: rewards daggers for getting around a foe.
     */
    public static final EnchantmentDef BACKSTAB = EnchantmentDef.ofWeapon("backstab", 4, Set.of(ItemType.DAGGERS), 20,
        level -> new Backstab(20 * level));
    /**
     * Pulls the foes around whoever was hit together, from 1.5 tiles, half a tile further per level: sets up arrows that
     * pierce and Arrow Rain.
     */
    public static final EnchantmentDef GRAVITY = EnchantmentDef.ofWeapon("gravity", 3, Set.of(ItemType.BOW), 20,
        level -> new Gravity(new Sphere(1 + 0.5f * level)));
    /**
     * Passes 40% of the damage a kill had to spare on to those around, 30% more per level: no big hit is wasted on a
     * weak foe.
     */
    public static final EnchantmentDef OVERKILL = EnchantmentDef.ofWeapon("overkill", 3, Set.of(ItemType.STAFF), 25,
        level -> new Overkill(10 + 30 * level));

    // Helmets.

    /**
     * Gives back 4 mana per level on each kill, for more abilities in a fight with many weak foes.
     */
    public static final EnchantmentDef SIPHON = EnchantmentDef.ofPerks("siphon", 3, HELMETS, 20,
        level -> List.of(new ManaOnKill(4 * level)));
    /**
     * Regains 1 more mana per second per level.
     */
    public static final EnchantmentDef CLARITY = EnchantmentDef.ofBonuses("clarity", 3, HELMETS, 25,
        level -> List.of(Bonus.flat(Stat.MANA_REGEN, level)));
    /**
     * Raises ability damage by 8 per level, more on a helmet of a higher level.
     */
    public static final EnchantmentDef FOCUS = EnchantmentDef.growingBonuses("focus", 3, HELMETS, 25,
        (level, item) -> List.of(Bonus.flat(Stat.ABILITY_DAMAGE, 8 * level * ItemGrowth.damage(item))));

    // Chestplates.

    /**
     * Raises defense by 5 per level.
     */
    public static final EnchantmentDef PROTECTION = EnchantmentDef.ofBonuses("protection", 4, CHESTPLATES, 20,
        level -> List.of(Bonus.flat(Stat.DEFENSE, 5 * level)));
    /**
     * Hurts back whoever hits its wearer by 2 per level, more on a chestplate of a higher level.
     */
    public static final EnchantmentDef THORNS = EnchantmentDef.growingPerks("thorns", 3, CHESTPLATES, 18,
        (level, item) -> List.of(new Thorns(2 * level * ItemGrowth.damage(item))));
    /**
     * Raises maximum health by 10 per level, more on a chestplate of a higher level.
     */
    public static final EnchantmentDef GROWTH = EnchantmentDef.growingBonuses("growth", 4, CHESTPLATES, 20,
        (level, item) -> List.of(Bonus.flat(Stat.MAX_HEALTH, 10 * level * ItemGrowth.health(item))));
    /**
     * Keeps its wearer alive through a killing hit once every 3 minutes, one less per level, with a short shield to get
     * away behind, stronger on a chestplate of a higher level.
     */
    public static final EnchantmentDef LAST_STAND = EnchantmentDef.growingPerks("last_stand", 3, CHESTPLATES, 30,
        (level, item) -> List.of(new LastStand(240 - 60 * level, 10 * level * ItemGrowth.health(item))));

    // Boots.

    /**
     * Walks 15% faster per level for a moment after being hurt, to step out of what comes next.
     */
    public static final EnchantmentDef GETAWAY = EnchantmentDef.ofPerks("getaway", 3, BOOTS, 18,
        level -> List.of(new Getaway(level)));
    /**
     * Walks 0.15 tiles per second faster per level, always.
     */
    public static final EnchantmentDef SWIFTNESS = EnchantmentDef.ofBonuses("swiftness", 3, BOOTS, 25,
        level -> List.of(Bonus.flat(Stat.MOVE_SPEED, 0.15 * level)));
    /**
     * Dodges 4% more hits per level.
     */
    public static final EnchantmentDef EVASION = EnchantmentDef.ofBonuses("evasion", 3, BOOTS, 25,
        level -> List.of(Bonus.flat(Stat.DODGE_CHANCE, 0.04 * level)));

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
