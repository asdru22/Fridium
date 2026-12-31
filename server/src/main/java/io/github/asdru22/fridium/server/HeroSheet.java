package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.progression.RaisePrice;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.progression.Progress;
import io.github.asdru22.fridium.server.save.HeroSheetData;
import io.github.asdru22.fridium.server.save.SavedItem;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToLongBiFunction;

/**
 * Everything a hero keeps beyond one body: its class, base stats, skills, items and progress (level, XP,
 * coins). Each body,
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
        SKILLS, INVENTORY, PROGRESS, BASE_STATS
    }

    /**
     * What a purchase of {@link #buyOffer}, {@link #raiseItem} or {@link #buy} changes.
     */
    static final Set<Part> BOUGHT_PARTS = Set.of(Part.INVENTORY, Part.PROGRESS);

    private final HeroClass kind;
    private final SkillsComponent skills;
    private final InventoryComponent inventory;
    private final Progress progress;
    private final HeroBaseStats baseStats;

    private HeroSheet(HeroStart start) {
        this.kind = start.hero();
        this.progress = start.newProgress();
        this.skills = start.newSkills();
        this.inventory = start.newInventory();
        this.baseStats = start.newBaseStats();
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
        var worn = new ArrayList<SavedItem>();
        var bag = new ArrayList<SavedItem>();
        for (int i = 0; i < InventoryComponent.CELLS; i++) {
            var slot = InventoryComponent.slotOf(i).orElse(null);
            var into = slot == null ? bag : worn;
            inventory.get(i).ifPresent(item -> into.add(SavedItem.of(item, slot)));
        }
        data.worn = worn.toArray(SavedItem[]::new);
        data.bag = bag.toArray(SavedItem[]::new);
        var changes = baseStats.changes();
        data.baseStats = changes.keySet().stream().map(Stat::id).toArray(String[]::new);
        data.baseStatValues = changes.values().stream().mapToDouble(Double::doubleValue).toArray();
        return data;
    }

    /**
     * Read only, for state messages: change skills through {@link #unlockSkill} and {@link #resetSkills}.
     */
    SkillsComponent skills() {
        return skills;
    }

    /**
     * Read only, for state messages: change items through {@link #moveItem}, {@link #buy}, {@link #buyOffer} and
     * {@link #raiseItem}.
     */
    InventoryComponent inventory() {
        return inventory;
    }

    /**
     * Read only, for state messages: change it through {@link #gainXp}, {@link #addCoins}, {@link #sell},
     * {@link #buy}, {@link #buyOffer} and {@link #raiseItem}.
     */
    Progress progress() {
        return progress;
    }

    /**
     * Read only, for state messages: change them through {@link #setBaseStat}.
     */
    HeroBaseStats baseStats() {
        return baseStats;
    }

    /**
     * Spawns a new body for this hero at (f, g): its skills and worn items applied, at its level.
     */
    Entity spawn(World world, float f, float g) {
        return Hero.spawn(world, Heroes.of(kind), baseStats.current(), f, g, skills, inventory)
            .addComponent(LevelComponent.class, new LevelComponent(progress.level()));
    }

    /**
     * Brings a living body in line with the {@code changed} parts of this sheet, as a change method returned them:
     * the body takes the hero's level after XP, its stats and perks follow what it wears after an item change, and its
     * health and mana maxima what it unlocked after a skill change, and its base stats those of the sheet. A
     * sheet with no body (a dead hero) skips this: the next {@link #spawn} starts from the sheet.
     */
    void refresh(Entity body, Set<Part> changed) {
        if (changed.contains(Part.PROGRESS))
            body.getComponent(LevelComponent.class).ifPresent(l -> l.level = progress.level());
        if (changed.contains(Part.INVENTORY)) Hero.equipmentChanged(body);
        if (changed.contains(Part.SKILLS)) Hero.maximaChanged(body);
        if (changed.contains(Part.BASE_STATS)) Hero.baseStatsChanged(body, baseStats.current());
    }

    /**
     * Adds {@code amount} XP. Each level gained gives {@link LevelRewards#skillPoints} skill points; {@link #refresh}
     * hands the new level to the body.
     */
    Set<Part> gainXp(int amount) {
        int levels = progress.gainXp(amount);
        if (levels == 0) return EnumSet.of(Part.PROGRESS);
        skills.grantPoints(LevelRewards.skillPoints(levels));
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
     * Makes {@code amount} its coins.
     */
    Set<Part> setCoins(int amount) {
        progress.setCoins(amount);
        return EnumSet.of(Part.PROGRESS);
    }

    /**
     * Makes {@code total} all the XP it gained since level 0, its level following. Levels gained give skill points as in
     * {@link #gainXp}; levels lost take theirs back, as far as they are unspent. Unlocked skills and worn items stay.
     */
    Set<Part> setTotalXp(int total) {
        int levels = progress.setTotalXp(total);
        if (levels == 0) return EnumSet.of(Part.PROGRESS);
        skills.setPoints(Math.max(0, skills.points() + LevelRewards.skillPoints(levels)));
        return EnumSet.of(Part.PROGRESS, Part.SKILLS);
    }

    /**
     * Makes {@code points} its skill points left to spend.
     */
    Set<Part> setSkillPoints(int points) {
        skills.setPoints(points);
        return EnumSet.of(Part.SKILLS);
    }

    /**
     * Makes {@code value} its base {@code stat} for good, within limits ({@link HeroBaseStats#set}).
     */
    Set<Part> setBaseStat(Stat stat, double value) {
        baseStats.set(stat, value);
        return EnumSet.of(Part.BASE_STATS);
    }

    /**
     * Puts up to {@code count} copies of {@code item} in the bag; returns how many it had room for.
     */
    int give(ItemInstance item, int count) {
        int given = 0;
        while (given < count && inventory.store(item)) given++;
        return given;
    }

    /**
     * Sells the item in bag cell {@code cell} for its {@link io.github.asdru22.fridium.content.items.ItemDef#value}:
     * the cell empties and the coins are added. Only bag items are sold, so no body changes; an empty cell or an equip
     * slot changes nothing.
     */
    Set<Part> sell(int cell) {
        if (cell < 0 || cell >= InventoryComponent.BAG) return EnumSet.noneOf(Part.class);
        return inventory.remove(cell).map(item -> {
            progress.addCoins(item.def().value());
            return (Set<Part>) EnumSet.of(Part.INVENTORY, Part.PROGRESS);
        }).orElse(EnumSet.noneOf(Part.class));
    }

    /**
     * Buys {@code item} for {@code price} coins: it goes in the bag and the coins go, or nothing changes at all.
     * Once {@link TradeAnswer#BOUGHT}, {@link #BOUGHT_PARTS} changed.
     */
    TradeAnswer buy(ItemInstance item, int price) {
        if (inventory.firstFree() < 0) return TradeAnswer.BAG_FULL;
        // There is room, so nothing can fail once it is paid.
        if (!progress.spend(price)) return TradeAnswer.TOO_POOR;
        inventory.store(item);
        return TradeAnswer.BOUGHT;
    }

    /**
     * Takes the item out of bag cell {@code cell}, for the caller to put in the world. Only bag items are dropped, as
     * with {@link #sell}: an empty cell or an equip slot gives nothing and changes nothing.
     */
    Optional<ItemInstance> drop(int cell) {
        if (cell < 0 || cell >= InventoryComponent.BAG) return Optional.empty();
        return inventory.remove(cell);
    }

    /**
     * Spends skill points on the skill with id {@code id}, if its requirements and cost allow. A skill acts on a body
     * as it is unlocked, so {@code body} is the hero's living body; {@link #refresh} then brings its maxima in line.
     */
    Set<Part> unlockSkill(String id, Entity body) {
        var stats = body.getComponent(StatsComponent.class);
        var abilities = body.getComponent(AbilitiesComponent.class);
        boolean unlocked = id != null && stats.isPresent() && abilities.isPresent()
            && skills.unlockById(id, stats.get(), abilities.get());
        if (unlocked) Hero.skillsChanged(body);
        return unlocked ? EnumSet.of(Part.SKILLS) : EnumSet.noneOf(Part.class);
    }

    /**
     * Forgets every skill and gives back the points each cost ({@link Hero#forgetSkills}); without any, nothing changes.
     * What the hero's living {@code body} brought into {@code world}, its pets and totems too, goes with them, that of
     * artefacts as well. {@link #refresh} then brings its maxima in line. Call outside {@link World} iteration.
     */
    Set<Part> resetSkills(World world, Entity body) {
        if (skills.spent() == 0) return EnumSet.noneOf(Part.class);
        Hero.forgetSkills(body);
        Belongings.despawn(world, body);
        return EnumSet.of(Part.SKILLS);
    }

    /**
     * Swaps two inventory cells, if the items fit where they go and the hero's level has opened the slots they
     * would be worn in; {@link #refresh} makes the body's stats follow what it now wears.
     */
    Set<Part> moveItem(int from, int to) {
        if (!inventory.levelAllows(from, to, progress.level()) || !inventory.move(from, to)) return EnumSet.noneOf(Part.class);
        return EnumSet.of(Part.INVENTORY);
    }

    /**
     * An enchanter sees every item of the hero, worn or in the bag: those none saw before get offers, rolled from
     * {@code seeds} ({@link InventoryComponent#showOffers}).
     */
    Set<Part> showOffers(ToLongBiFunction<ItemDef, Integer> seeds) {
        return inventory.showOffers(seeds) ? EnumSet.of(Part.INVENTORY) : EnumSet.noneOf(Part.class);
    }

    /**
     * Buys offer number {@code offer}, from 0, of the item in inventory cell {@code cell}, whose offers must still be
     * those named {@code ticket}: takes its price and enchants the item, which gets new offers, or changes nothing at
     * all. Once {@link OfferAnswer#BOUGHT}, {@link #BOUGHT_PARTS} changed; on a worn item {@link #refresh} changes the
     * body's stats and perks.
     */
    OfferAnswer buyOffer(int cell, int offer, int ticket) {
        var enchant = inventory.get(cell).flatMap(item -> item.offer(offer, ticket));
        if (enchant.isEmpty()) return OfferAnswer.GONE;
        // An offer is only given out while the item can take it, so nothing can fail once it is paid.
        if (!progress.spend(enchant.get().price())) return OfferAnswer.TOO_POOR;
        inventory.enchant(cell, enchant.get());
        return OfferAnswer.BOUGHT;
    }

    /**
     * Raises the item in inventory cell {@code cell}, worn or in the bag, to level {@code to} for its {@link RaisePrice},
     * or changes nothing at all. The item must still be as its player saw it, by its stamp {@code seen}, and below that level. Once
     * {@link OfferAnswer#BOUGHT}, {@link #BOUGHT_PARTS} changed; on a worn item {@link #refresh} changes the body's
     * stats and perks, and as with any change of equipment a higher maximum gives no health.
     */
    OfferAnswer raiseItem(int cell, int seen, int to) {
        var item = inventory.get(cell).filter(i -> i.level() < to && i.stamp() == seen);
        if (item.isEmpty()) return OfferAnswer.GONE;
        // It is there and below the level, so nothing can fail once it is paid.
        if (!progress.spend(RaisePrice.of(item.get().level(), to))) return OfferAnswer.TOO_POOR;
        inventory.raise(cell, to);
        return OfferAnswer.BOUGHT;
    }
}
