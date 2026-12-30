package io.github.asdru22.fridium.systems.inventory;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.loot.Finder;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.IntFunction;

/**
 * Server side: a living hero opens a chest for their player when the player clicks it (a
 * {@link io.github.asdru22.fridium.net.Protocol.Interact} that {@link #request} queues) and the hero is in reach. It
 * opens once per player: that player's own roll of the chest's table pops out of it, for them only, and the chest
 * disappears from their view ({@link Chest}). Other players still see it and open it
 * for their own roll. A shut chest, whose boss lives, opens for nobody. Add it after physics, so the drops land, and after
 * {@link io.github.asdru22.fridium.systems.level.DoorLockSystem}.
 */
public final class ChestSystem implements GameSystem {
    private final LootRolls rolls;
    /**
     * Whose the loot is, by the connection of the hero who opened the chest.
     */
    private final PlayerIds ids;
    /**
     * The hero the player of each connection plays, whose class decides what it finds more often.
     */
    private final IntFunction<HeroDef> heroes;
    /**
     * Where the chests stand.
     */
    private final LootPlace place;
    /**
     * Told of every chest a player opened.
     */
    private final Listener opened;
    /**
     * Clicks not handled yet. Filled and drained on the tick thread.
     */
    private final Queue<Request> requests = new ArrayDeque<>();

    /**
     * Rolls each player's loot from {@code rolls}, as found at {@code place} by the hero {@code heroes} names, for the
     * player {@code ids} names, and tells {@code opened} of every chest a player opened.
     */
    public ChestSystem(LootRolls rolls, PlayerIds ids, IntFunction<HeroDef> heroes, LootPlace place, Listener opened) {
        this.rolls = rolls;
        this.ids = ids;
        this.heroes = heroes;
        this.place = place;
        this.opened = opened;
    }

    /**
     * Queues {@code hero}'s click on the chest with network id {@code chestId}, for the next update.
     */
    public void request(Entity hero, int chestId) {
        requests.add(new Request(hero, chestId));
    }

    @Override
    public void update(World world, float delta) {
        for (Request r; (r = requests.poll()) != null; ) handle(world, r);
    }

    private void handle(World world, Request request) {
        var hero = request.hero();
        if (!world.contains(hero) || hero.hasComponent(DyingComponent.class)) return;
        var connection = hero.getComponent(ClientConnectionComponent.class);
        var from = hero.getComponent(TransformComponent.class);
        if (connection.isEmpty() || from.isEmpty()) return;
        var found = world.find(ChestComponent.class, NetIdComponent.class, (e, c, id) -> id.id() == request.chestId());
        if (found.isEmpty()) return;
        var contents = found.get().getComponent(ChestComponent.class).orElseThrow();
        var at = found.get().getComponent(TransformComponent.class);
        int id = connection.get().connectionId();
        if (at.isEmpty() || contents.shut || contents.openedBy.contains(id)) return;
        if (!Reach.within(from.get().pos, at.get().pos, Props.CHEST.reach())) return;
        var owner = ids.of(id);
        if (owner == null) return;
        contents.openedBy.add(id);
        opened.opened(id, found.get());
        LootDrops.popFor(world, rolls.of(found.get(), id), contents.table,
            new Finder(heroes.apply(id), Combat.stat(hero, Stat.LUCK), place), at.get().pos, owner, ids);
    }

    private record Request(Entity hero, int chestId) {
    }

    @FunctionalInterface
    public interface Listener {
        /**
         * The hero of the player with {@code connectionId} opened {@code chest}.
         */
        void opened(int connectionId, Entity chest);
    }
}
