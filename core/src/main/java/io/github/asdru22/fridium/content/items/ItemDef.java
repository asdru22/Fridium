package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.Description;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * An equippable a player can carry in their inventory: data only, one instance per id in {@link Items}. Items hold no
 * state of their own, so server and clients look them up there by {@link #id}, the only thing sent over the network.
 *
 * @param id      unique key in {@link Items}
 * @param sprite  the icon the inventory screen draws; {@code Sprites.MISSING} for an item nobody drew yet. A name only:
 *                the server holds no textures.
 * @param type    the slot it is worn in, and for weapons what a hero checks to allow it
 * @param rarity  how rare it is: its name colour and the light beam over it on the floor
 * @param level   the hero level it takes to wear it; below that it can only sit in the bag
 * @param set     the armor set it is a piece of, or null for none
 * @param bonuses what it adds to its wearer's stats
 * @param shape   for a melee weapon, the shape of its attacks; null for anything else, a bow included. How far they
 *                reach and how hard they push come from its stats ({@link Stat#RANGE}, {@link Stat#KNOCKBACK}), so
 *                other items and effects can change them too.
 * @param combo   for a melee weapon, the strikes each attack makes, their share of its damage and the time between them
 *                ({@link Combo#SINGLE} for one); null for anything else
 * @param projectile for a ranged weapon, what each attack shoots, such as an arrow or a fireball; null for anything
 *                else. Like a melee weapon's, how far it flies, how fast and how hard it pushes come from its stats
 *                ({@link Stat#RANGE}, {@link Stat#PROJECTILE_SPEED}, {@link Stat#KNOCKBACK}).
 * @param value   coins it sells for; the factories take its {@link Rarity#value}
 * @param activation for an active artefact, what using it does; null for anything else, passive artefacts included
 */
public record ItemDef(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                      ArmorSetDef set, List<Bonus> bonuses, AttackShape shape, Combo combo, ProjectileDef projectile,
                      int value, Activation activation)
    implements Equippable {
    public ItemDef {
        if (shape != null && projectile != null)
            throw new IllegalArgumentException(id + ": a weapon either swings or shoots");
        if ((shape == null) != (combo == null))
            throw new IllegalArgumentException(id + ": a melee weapon, and only one, has a combo");
        if (rarity == null) throw new IllegalArgumentException(id + ": no rarity");
        if (activation != null && type != ItemType.ARTEFACT)
            throw new IllegalArgumentException(id + ": only an artefact may be used");
        if (level < 0) throw new IllegalArgumentException(id + ": negative level");
        if (value < 0) throw new IllegalArgumentException(id + ": negative value");
        bonuses = List.copyOf(bonuses);
    }

    /**
     * An item whose attacks, if it has a {@code shape}, strike once ({@link Combo#SINGLE}).
     */
    public ItemDef(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level, ArmorSetDef set,
                   List<Bonus> bonuses, AttackShape shape, ProjectileDef projectile, int value, Activation activation) {
        this(id, sprite, type, rarity, level, set, bonuses, shape, shape == null ? null : Combo.SINGLE, projectile,
            value, activation);
    }

    /**
     * An item of level 0 with {@code bonuses} that neither swings nor shoots. Registers itself in {@link Items}, so only call it
     * for the constant of an item, in a group class listed there.
     */
    public static ItemDef of(String id, SpriteRef sprite, ItemType type, Rarity rarity,
                             Bonus... bonuses) {
        return of(id, sprite, type, rarity, 0, null, bonuses);
    }

    /**
     * An item that takes {@code level} to wear; otherwise like {@link #of}.
     */
    public static ItemDef of(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                             Bonus... bonuses) {
        return of(id, sprite, type, rarity, level, null, bonuses);
    }

    /**
     * A piece of armor {@code set}; otherwise like {@link #of}.
     */
    public static ItemDef of(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                             ArmorSetDef set, Bonus... bonuses) {
        return register(new ItemDef(id, sprite, type, rarity, level, set, List.of(bonuses), null, null, rarity.value,
            null));
    }

    /**
     * A melee weapon of level 0 with single-strike attacks of {@code shape}; registers itself like {@link #of}.
     */
    public static ItemDef weapon(String id, SpriteRef sprite, ItemType type, Rarity rarity,
                                 AttackShape shape, Bonus... bonuses) {
        return weapon(id, sprite, type, rarity, 0, shape, Combo.SINGLE, bonuses);
    }

    /**
     * A melee weapon of level 0 whose attacks of {@code shape} strike as {@code combo}; registers itself like
     * {@link #of}.
     */
    public static ItemDef weapon(String id, SpriteRef sprite, ItemType type, Rarity rarity,
                                 AttackShape shape, Combo combo, Bonus... bonuses) {
        return weapon(id, sprite, type, rarity, 0, shape, combo, bonuses);
    }

    /**
     * A melee weapon that takes {@code level} to wear; otherwise like {@link #weapon}.
     */
    public static ItemDef weapon(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                                 AttackShape shape, Bonus... bonuses) {
        return weapon(id, sprite, type, rarity, level, shape, Combo.SINGLE, bonuses);
    }

    /**
     * A melee weapon that takes {@code level} to wear, whose attacks strike as {@code combo}; otherwise like
     * {@link #weapon}.
     */
    public static ItemDef weapon(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                                 AttackShape shape, Combo combo, Bonus... bonuses) {
        return register(new ItemDef(id, sprite, type, rarity, level, null, List.of(bonuses), shape, combo, null,
            rarity.value, null));
    }

    /**
     * A ranged weapon of level 0 whose attacks shoot {@code projectile}; registers itself like {@link #of}.
     */
    public static ItemDef ranged(String id, SpriteRef sprite, ItemType type, Rarity rarity,
                                 ProjectileDef projectile, Bonus... bonuses) {
        return ranged(id, sprite, type, rarity, 0, projectile, bonuses);
    }

    /**
     * A ranged weapon that takes {@code level} to wear; otherwise like {@link #ranged}.
     */
    public static ItemDef ranged(String id, SpriteRef sprite, ItemType type, Rarity rarity, int level,
                                 ProjectileDef projectile, Bonus... bonuses) {
        return register(new ItemDef(id, sprite, type, rarity, level, null, List.of(bonuses), null, projectile,
            rarity.value, null));
    }

    /**
     * An artefact its wearer uses with the artefact key, doing {@code activation}; registers itself like {@link #of}.
     */
    public static ItemDef artefact(String id, SpriteRef sprite, Rarity rarity, int level,
                                   Activation activation, Bonus... bonuses) {
        return register(new ItemDef(id, sprite, ItemType.ARTEFACT, rarity, level, null, List.of(bonuses), null, null,
            rarity.value, activation));
    }

    private static ItemDef register(ItemDef item) {
        return Items.REGISTRY.register(item);
    }

    /**
     * Tags this item's stat modifiers with its {@link #id}, so they are removed together on unequip.
     */
    @Override
    public Source source() {
        return new Source.Item(id);
    }

    /**
     * A fresh tree of its modifiers each call: the stats that wear it own and change theirs.
     */
    @Override
    public StatNode stats() {
        var source = source();
        return StatNode.of(bonuses.stream().map(b -> b.build(source)).toArray(StatNode[]::new));
    }

    /**
     * What it does, for an artefact (other items have no description text): the bundle's
     * {@code item.<id>.description}, naming each stat it changes by the stat's name in lower case ({@code {max_health}};
     * a percent as the percent), and for an active one the numbers of its {@link Activation}.
     */
    public Description description() {
        var args = DescriptionArgs.of(stats());
        return Description.of(Description.key("item", id), activation == null ? args : args.and(activation));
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
    }

    /**
     * How an active artefact is used.
     *
     * @param action   what a use does
     * @param cooldown seconds before it can be used again
     * @param aimed    whether it acts toward the cursor, so its wearer turns that way first
     * @param manaCost mana each use takes from its wearer's {@code ManaComponent}, like an ability's
     */
    public record Activation(ArtefactAction action, float cooldown, boolean aimed, double manaCost)
        implements DescriptionArgs {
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
         * Its action's numbers, then {@code cooldown} in seconds for the wearer
         * ({@link Combat#cooldown(StatsComponent, float)}) and {@code mana}.
         */
        @Override
        public Map<String, Double> args(StatsComponent stats) {
            var args = new HashMap<>(action.args(stats));
            args.put("cooldown", (double) Combat.cooldown(stats, cooldown));
            args.put("mana", manaCost);
            return args;
        }
    }
}
