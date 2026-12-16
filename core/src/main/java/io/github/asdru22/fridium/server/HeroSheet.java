package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.progression.Progress;
import io.github.asdru22.fridium.server.save.HeroSheetData;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Everything a hero keeps beyond one body: its class, skills, items and progress (level, XP, coins). Each body,
 * {@link #spawn spawned} at the start of a level and again after every death, is built from it, so all of it survives
 * death and moving to another level. The rules that join these parts (a level-up gives skill points, worn items set
 * the body's stats) live here, so {@link Match} only decides who may act and tells clients what changed.
 * <p>
 * Methods that change a body take it as {@code body}: the player's living hero, or null between a death and the
 * respawn, when only the sheet changes and the next body picks it up. Each returns the {@link Part}s that changed, so
 * the caller knows which states to send; an empty set means nothing changed.
 */
final class HeroSheet {
    /**
     * A part of the sheet its client has a mirror of, sent as its own message.
     */
    enum Part {
        SKILLS, INVENTORY, PROGRESS
    }

    private final HeroClass kind;
    private final SkillsComponent skills;
    private final InventoryComponent inventory;
    private final Progress progress;

    private HeroSheet(HeroStart start) {
        this.kind = start.hero();
        this.progress = start.newProgress();
        this.skills = start.newSkills();
        this.inventory = start.newInventory();
    }

    /**
     * A new hero as {@code start} says: the one way to make a sheet.
     *
     * @throws IllegalArgumentException for a start no hero can have, such as a worn item its class cannot use
     */
    static HeroSheet of(HeroStart start) {
        return new HeroSheet(start);
    }

    HeroClass kind() {
        return kind;
    }

    /**
     * The sheet as a save keeps it; {@link HeroSheetData#toStart} and {@link #of} make an equal sheet from it. Bag
     * items keep their order, not their cells.
     */
    HeroSheetData toData() {
        var data = new HeroSheetData();
        data.hero = kind;
        data.level = progress.level();
        data.xp = progress.xp();
        data.coins = progress.coins();
        data.skillPoints = skills.points();
        data.skills = skills.unlockedIds();
        var worn = new ArrayList<Protocol.ItemData>();
        var bag = new ArrayList<Protocol.ItemData>();
        for (int i = 0; i < InventoryComponent.CELLS; i++) {
            var item = inventory.get(i);
            if (item != null) (i < InventoryComponent.BAG ? bag : worn).add(item.toData());
        }
        data.worn = worn.toArray(Protocol.ItemData[]::new);
        data.bag = bag.toArray(Protocol.ItemData[]::new);
        return data;
    }

    /**
     * Read only, for state messages: change skills through {@link #unlockSkill}.
     */
    SkillsComponent skills() {
        return skills;
    }

    /**
     * Read only, for state messages: change items through {@link #moveItem} and {@link #enchant}.
     */
    InventoryComponent inventory() {
        return inventory;
    }

    /**
     * Read only, for state messages: change it through {@link #gainXp}, {@link #addCoins} and {@link #sell}.
     */
    Progress progress() {
        return progress;
    }

    /**
     * Spawns a new body for this hero at (f, g): its skills and worn items applied, at its level.
     */
    Entity spawn(World world, float f, float g) {
        return Hero.spawn(world, Heroes.of(kind), f, g, skills, inventory)
            .addComponent(LevelComponent.class, new LevelComponent(progress.level()));
    }

    /**
     * Adds {@code amount} XP. Each level gained gives {@link LevelRewards#skillPoints} skill points, and the
     * body takes the new level at once.
     */
    Set<Part> gainXp(int amount, Entity body) {
        int levels = progress.gainXp(amount);
        if (levels == 0) return EnumSet.of(Part.PROGRESS);
        skills.grantPoints(LevelRewards.skillPoints(levels));
        if (body != null) body.getComponent(LevelComponent.class).ifPresent(l -> l.level = progress.level());
        return EnumSet.of(Part.PROGRESS, Part.SKILLS);
    }

    /**
     * Adds {@code amount} coins, such as a pile its hero took.
     */
    Set<Part> addCoins(int amount) {
        progress.addCoins(amount);
        return EnumSet.of(Part.PROGRESS);
    }

    /**
     * Sells the item in bag cell {@code cell} for its {@link io.github.asdru22.fridium.content.items.ItemDef#value}:
     * the cell empties and the coins are added. Only bag items are sold, so no body changes; an empty cell or an equip
     * slot changes nothing.
     */
    Set<Part> sell(int cell) {
        if (cell < 0 || cell >= InventoryComponent.BAG) return EnumSet.noneOf(Part.class);
        var item = inventory.remove(cell);
        if (item == null) return EnumSet.noneOf(Part.class);
        progress.addCoins(item.def().value());
        return EnumSet.of(Part.INVENTORY, Part.PROGRESS);
    }

    /**
     * Takes the item out of bag cell {@code cell}, for the caller to put in the world. Only bag items are dropped, as
     * with {@link #sell}: an empty cell or an equip slot gives nothing and changes nothing.
     */
    Optional<ItemInstance> drop(int cell) {
        if (cell < 0 || cell >= InventoryComponent.BAG) return Optional.empty();
        return Optional.ofNullable(inventory.remove(cell));
    }

    /**
     * Spends skill points on the skill with id {@code id}, if its requirements and cost allow. A skill acts on a body
     * as it is unlocked, so nothing is unlocked without one.
     */
    Set<Part> unlockSkill(String id, Entity body) {
        if (body == null || id == null) return EnumSet.noneOf(Part.class);
        var stats = body.getComponent(StatsComponent.class).orElse(null);
        var abilities = body.getComponent(AbilitiesComponent.class).orElse(null);
        boolean unlocked = stats != null && abilities != null && skills.unlockById(id, stats, abilities);
        return unlocked ? EnumSet.of(Part.SKILLS) : EnumSet.noneOf(Part.class);
    }

    /**
     * Swaps two inventory cells, if the items fit where they go and the hero's level is high enough for what would be
     * worn; the body's stats follow what it now wears.
     */
    Set<Part> moveItem(int from, int to, Entity body) {
        if (!inventory.levelAllows(from, to, progress.level()) || !inventory.move(from, to)) return EnumSet.noneOf(Part.class);
        if (body != null) Hero.equipmentChanged(body);
        return EnumSet.of(Part.INVENTORY);
    }

    /**
     * Applies {@code enchant} to the item in inventory cell {@code cell}, as {@link InventoryComponent#enchant} does;
     * on a worn item the body's stats and perks change at once. Nothing changes if the cell is empty or its item
     * cannot take {@code enchant}.
     */
    Set<Part> enchant(int cell, Enchant enchant, Entity body) {
        if (!inventory.enchant(cell, enchant)) return EnumSet.noneOf(Part.class);
        if (body != null) Hero.equipmentChanged(body);
        return EnumSet.of(Part.INVENTORY);
    }
}
