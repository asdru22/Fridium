package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.StatGiver;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.HashMap;
import java.util.List;
import java.util.function.IntFunction;

/**
 * An equippable a player can carry in their inventory: data only, one instance per id in {@link Items}. Items hold no
 * state of their own, so server and clients look them up there by {@link #id}. The level of a copy, and what was done to
 * it, are its {@link io.github.asdru22.fridium.items.ItemInstance}'s; numbers here are those of level 1.
 *
 * @param id      unique key in {@link Items}
 * @param sprite  the icon the inventory screen draws; {@code Sprites.MISSING} for an item nobody drew yet. A name only:
 *                the server holds no textures.
 * @param type    the slot it is worn in, and for weapons what a hero checks to allow it
 * @param rarity  how unusual it is, never how strong: how often it is found, its name colour and the light beam over it
 *                on the floor
 * @param set     the armor set it is a piece of, or null for none
 * @param bonuses what it adds to its wearer's stats
 * @param shape   for a melee weapon, the shape of its attacks; null for anything else, a bow included. How far they
 *                reach and how hard they push come from its stats ({@link Stat#RANGE}, {@link Stat#KNOCKBACK}), so
 *                other items and effects can change them too.
 * @param combo   for a melee weapon, the strikes each attack makes, their share of its damage and the time between them
 *                ({@link Combo#SINGLE} for one); null for anything else
 * @param throughWalls for a melee weapon, whether its strikes also hit whom a wall hides from its holder; false for
 *                anything else
 * @param projectile for a ranged weapon, what each attack shoots, such as an arrow or a fireball; null for anything
 *                else. Like a melee weapon's, how far it flies, how fast and how hard it pushes come from its stats
 *                ({@link Stat#RANGE}, {@link Stat#PROJECTILE_SPEED}, {@link Stat#KNOCKBACK}).
 * @param value   coins it sells for; {@link ItemBuilder} takes its {@link Rarity#value} unless told otherwise
 * @param activation for an active artefact, what using it does; null for anything else, passive artefacts included
 * @param perksAt    what it does about hits beyond stats, on a copy of a level from 1; its {@link #perks}
 * @param described  whether the bundle says what it does ({@code item.<id>.description}), shown in its detailed tooltip;
 *                   an active artefact's always does. It leaves out the stats it gives, which the tooltip lists
 * @param lore    whether the bundle holds lore for it ({@code item.<id>.lore}), shown in its detailed tooltip
 */
public record ItemDef(String id, SpriteRef sprite, ItemType type, Rarity rarity,
                      ArmorSetDef set, List<Bonus> bonuses, AttackShape shape, Combo combo, boolean throughWalls,
                      ProjectileDef projectile,
                      int value, Activation activation,
                      IntFunction<List<Perk>> perksAt, boolean described, boolean lore)
    implements StatGiver {
    /**
     * How close a hero must be to take one that lies in the world, in tiles.
     */
    public static final float REACH = 3;

    public ItemDef {
        if (shape != null && projectile != null)
            throw new IllegalArgumentException(id + ": a weapon either swings or shoots");
        if ((shape == null) != (combo == null))
            throw new IllegalArgumentException(id + ": a melee weapon, and only one, has a combo");
        if (throughWalls && shape == null)
            throw new IllegalArgumentException(id + ": only a melee weapon strikes through walls");
        if (rarity == null) throw new IllegalArgumentException(id + ": no rarity");
        if (activation != null && type != ItemType.ARTEFACT)
            throw new IllegalArgumentException(id + ": only an artefact may be used");
        if (value < 0) throw new IllegalArgumentException(id + ": negative value");
        if (activation != null && !described)
            throw new IllegalArgumentException(id + ": an active artefact says what it does");
        bonuses = List.copyOf(bonuses);
    }

    /**
     * Starts an item with {@code id}; it registers itself in {@link Items} when its builder's
     * {@link ItemBuilder#register} is called.
     */
    public static ItemBuilder builder(String id) {
        return new ItemBuilder(id);
    }

    /**
     * Tags this item's stat modifiers with its {@link #id}, so they are removed together on unequip.
     */
    @Override
    public Source source() {
        return new Source.Item(id);
    }

    /**
     * Its modifiers at level 1.
     */
    @Override
    public StatNode stats() {
        return stats(1);
    }

    /**
     * Its modifiers on a copy of {@code level} ({@link ItemGrowth#grown}). A fresh tree each call: the stats that wear it
     * own and change theirs.
     */
    public StatNode stats(int level) {
        var source = source();
        return StatNode.of(bonuses.stream().map(b -> ItemGrowth.grown(b, level).build(source)).toArray(StatNode[]::new));
    }

    /**
     * Whether it is made for {@code hero}, as loot asks to favour what a player can make use of: a weapon its class can
     * use, a piece of an armor set for it ({@link ArmorSetDef#suits}), and anything that is for no class in particular.
     */
    public boolean suits(HeroDef hero) {
        return hero.canUse(type) && (set == null || set.suits(hero.heroClass()));
    }

    /**
     * What a copy of {@code level}, from 1, does about hits: its own perks, whatever is enchanted on it. One that gives a
     * fixed amount grows it by itself, with {@link ItemGrowth}.
     */
    public List<Perk> perks(int level) {
        return perksAt.apply(level);
    }

    /**
     * What a copy of {@code level} does, for an item that is {@link #described}: the bundle's
     * {@code item.<id>.description}, naming each stat it changes by the stat's name in lower case ({@code {max_health}};
     * a percent as the percent), the numbers of its {@link #perks} and its {@link #projectile}, and for an active artefact those of its
     * {@link Activation}.
     */
    public Description description(int level) {
        var args = DescriptionArgs.of(stats(level)).and(DescriptionArgs.all(perks(level)));
        if (projectile != null) args = args.and(projectile);
        return Description.of(Description.key("item", id), activation == null ? args : args.and(activation.at(level)));
    }

    /**
     * One stat modifier an item gives, as {@link StatNode#flat}, {@link StatNode#percent} or
     * {@link StatNode#multiplier} would build it.
     */
    public record Bonus(Stat stat, StatNode.Type type, double value) {
        public static Bonus flat(Stat stat, double value) {
            return new Bonus(stat, StatNode.Type.FLAT, value);
        }

        public static Bonus percent(Stat stat, double percent) {
            return new Bonus(stat, StatNode.Type.PERCENT, percent);
        }

        public static Bonus multiplier(Stat stat, double value) {
            return new Bonus(stat, StatNode.Type.MULTIPLIER, value);
        }

        public StatNode build(Source source) {
            return type.node(stat, value, source);
        }

        /**
         * This bonus made {@code power} times as strong ({@link StatNode.Type#scaled}).
         */
        public Bonus scaled(double power) {
            return new Bonus(stat, type, type.scaled(value, power));
        }
    }

    /**
     * How an active artefact is used.
     *
     * @param action   what a use does
     * @param cooldown seconds before it can be used again
     * @param aimed    whether it acts toward the cursor, so its wearer turns that way first
     * @param manaCost mana each use takes from its wearer's {@code ManaComponent}, like an ability's
     */
    public record Activation(ArtefactAction action, float cooldown, boolean aimed, double manaCost) {
        public Activation {
            if (action == null) throw new IllegalArgumentException("no action");
            if (cooldown <= 0) throw new IllegalArgumentException("cooldown must be positive");
            if (manaCost < 0) throw new IllegalArgumentException("negative mana cost");
        }

        /**
         * One that costs no mana.
         */
        public Activation(ArtefactAction action, float cooldown, boolean aimed) {
            this(action, cooldown, aimed, 0);
        }

        /**
         * The numbers of one on an artefact of {@code level}: its action's, then {@code cooldown} in seconds for the wearer
         * ({@link Combat#cooldown(StatsComponent, float)}) and {@code mana}.
         */
        public DescriptionArgs at(int level) {
            return stats -> {
                var args = new HashMap<>(action.args(stats, stats.strength().ofArtefact(level)));
                args.put("cooldown", (double) Combat.cooldown(stats, cooldown));
                args.put("mana", manaCost);
                return args;
            };
        }
    }
}
