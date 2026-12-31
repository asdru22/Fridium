package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.content.items.ItemDef.Activation;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Builds an {@link ItemDef}, started by {@link ItemDef#builder}. {@link #sprite}, {@link #type} and {@link #rarity}
 * must be set; the rest default to an item in no set, with no bonuses or perks, that neither swings nor shoots nor
 * is used, selling for its rarity's {@link Rarity#value}.
 */
public final class ItemBuilder {
    private final String id;
    private SpriteRef sprite;
    private ItemType type;
    private Rarity rarity;
    private ArmorSetDef set;
    private final List<Bonus> bonuses = new ArrayList<>();
    private AttackShape shape;
    private Combo combo;
    private boolean throughWalls;
    private ProjectileDef projectile;
    private Integer value;
    private Activation activation;
    private IntFunction<List<Perk>> perks = level -> List.of();
    private boolean described;
    private boolean lore;

    ItemBuilder(String id) {
        this.id = id;
    }

    public ItemBuilder sprite(SpriteRef sprite) {
        this.sprite = sprite;
        return this;
    }

    public ItemBuilder type(ItemType type) {
        this.type = type;
        return this;
    }

    public ItemBuilder rarity(Rarity rarity) {
        this.rarity = rarity;
        return this;
    }

    /**
     * Makes it a piece of armor {@code set}.
     */
    public ItemBuilder set(ArmorSetDef set) {
        this.set = set;
        return this;
    }

    /**
     * Adds {@code bonuses} to what it gives its wearer.
     */
    public ItemBuilder bonuses(Bonus... bonuses) {
        this.bonuses.addAll(List.of(bonuses));
        return this;
    }

    /**
     * Makes it a melee weapon whose attacks of {@code shape} strike once ({@link Combo#SINGLE}).
     */
    public ItemBuilder melee(AttackShape shape) {
        return melee(shape, Combo.SINGLE);
    }

    /**
     * Makes it a melee weapon whose attacks of {@code shape} strike as {@code combo}.
     */
    public ItemBuilder melee(AttackShape shape, Combo combo) {
        this.shape = shape;
        this.combo = combo;
        return this;
    }

    /**
     * Has its strikes, as a melee weapon, hit through walls.
     */
    public ItemBuilder throughWalls() {
        throughWalls = true;
        return this;
    }

    /**
     * Makes it a ranged weapon whose attacks shoot {@code projectile}.
     */
    public ItemBuilder ranged(ProjectileDef projectile) {
        this.projectile = projectile;
        return this;
    }

    /**
     * Makes it an active artefact, used with the artefact key; its {@link #type} must be
     * {@link ItemType#ARTEFACT}.
     */
    public ItemBuilder activation(Activation activation) {
        this.activation = activation;
        return this;
    }

    /**
     * Gives its wearer {@code perks}, the same on a copy of any level.
     */
    public ItemBuilder perk(Perk... perks) {
        var same = List.of(perks);
        return perks(level -> same);
    }

    /**
     * Gives its wearer the perks {@code perks} says a copy of a level, from 1, has; in place of any given before.
     */
    public ItemBuilder perks(IntFunction<List<Perk>> perks) {
        this.perks = perks;
        return this;
    }

    /**
     * Has its detailed tooltip say what it does: the bundle's {@code item.<id>.description}. An active
     * artefact's always does; a passive one that gives nothing but stats needs none, as the tooltip lists them.
     */
    public ItemBuilder described() {
        this.described = true;
        return this;
    }

    /**
     * Gives it lore, shown in its detailed tooltip: the bundle's {@code item.<id>.lore}, where {@code \n} starts a new
     * line.
     */
    public ItemBuilder lore() {
        this.lore = true;
        return this;
    }

    /**
     * Coins it sells for, in place of its rarity's {@link Rarity#value}.
     */
    public ItemBuilder value(int value) {
        this.value = value;
        return this;
    }

    /**
     * The item, without registering it: for one-off items in tests.
     *
     * @throws NullPointerException     if the sprite, type or rarity is missing
     * @throws IllegalArgumentException for parts that do not fit together, as {@link ItemDef} checks
     */
    public ItemDef build() {
        Objects.requireNonNull(sprite, id + ": no sprite");
        Objects.requireNonNull(type, id + ": no type");
        Objects.requireNonNull(rarity, id + ": no rarity");
        return new ItemDef(id, sprite, type, rarity, set, bonuses, shape, combo, throughWalls, projectile,
            value == null ? rarity.value : value, activation, perks,
            described || activation != null, lore);
    }

    /**
     * The item, registered in {@link Items}: only call it for the constant of an item, in a group class of this
     * package.
     */
    ItemDef register() {
        return Items.REGISTRY.register(build());
    }
}
